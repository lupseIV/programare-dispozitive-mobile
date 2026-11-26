package main

import (
	"encoding/base64"
	"encoding/json"
	"errors"
	"log"
	"net/http"
	"os"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"time"
)

type API struct {
	store      *Store
	hub        *Hub
	uploadsDir string // photos are stored here and served at /uploads/<name>
	jwtSecret  []byte // HMAC key used to sign and verify the JWTs
}

func (a *API) listBooks(w http.ResponseWriter, r *http.Request) {
	qs := r.URL.Query()
	page := atoiDefault(qs.Get("page"), 1)
	size := atoiDefault(qs.Get("size"), 50)
	if page < 1 {
		page = 1
	}
	if size < 1 || size > 200 {
		size = 50
	}
	p := ListParams{
		UserID: userFrom(r).ID,
		Query:  strings.TrimSpace(qs.Get("q")),
		Genre:  qs.Get("genre"),
		Limit:  size,
		Offset: (page - 1) * size,
	}
	if v := qs.Get("read"); v != "" {
		b := v == "true" || v == "1"
		p.Read = &b
	}
	books, total, err := a.store.List(p)
	if err != nil {
		serverError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{
		"items": books,
		"total": total,
		"page":  page,
		"size":  size,
	})
}

func (a *API) getBook(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(w, r)
	if !ok {
		return
	}
	b, err := a.store.Get(userFrom(r).ID, id)
	if errors.Is(err, ErrNotFound) {
		writeError(w, http.StatusNotFound, "book not found")
		return
	} else if err != nil {
		serverError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, b)
}

func (a *API) createBook(w http.ResponseWriter, r *http.Request) {
	var in Book
	if !decodeAndValidate(w, r, &in) {
		return
	}
	in.Photo = "" // set only through PUT /api/books/{id}/photo
	b, err := a.store.Create(userFrom(r).ID, &in)
	if err != nil {
		serverError(w, err)
		return
	}
	a.hub.Notify(userFrom(r).ID, "created", b)
	writeJSON(w, http.StatusCreated, b)
}

func (a *API) updateBook(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(w, r)
	if !ok {
		return
	}
	var in Book
	if !decodeAndValidate(w, r, &in) {
		return
	}
	b, err := a.store.Update(userFrom(r).ID, id, &in)
	switch {
	case errors.Is(err, ErrNotFound):
		writeError(w, http.StatusNotFound, "book not found")
		return
	case errors.Is(err, ErrConflict):
		// return the current server version so the client can resolve the conflict
		writeJSON(w, http.StatusConflict, map[string]any{"error": "version conflict", "current": b})
		return
	case err != nil:
		serverError(w, err)
		return
	}
	a.hub.Notify(userFrom(r).ID, "updated", b)
	writeJSON(w, http.StatusOK, b)
}

func (a *API) deleteBook(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(w, r)
	if !ok {
		return
	}
	b, err := a.store.Delete(userFrom(r).ID, id)
	if errors.Is(err, ErrNotFound) {
		writeError(w, http.StatusNotFound, "book not found")
		return
	} else if err != nil {
		serverError(w, err)
		return
	}
	a.removePhotoFile(b.Photo)
	a.hub.Notify(userFrom(r).ID, "deleted", b)
	w.WriteHeader(http.StatusNoContent)
}

// photo names are chosen by the client (a random UUID) so the copy on the device and the
// uploaded copy share one name; the strict pattern also rules out paths like "../main.go"
var photoName = regexp.MustCompile(`^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.jpg$`)

const maxPhotoBytes = 8 << 20

// uploadPhoto stores the photo of a book: PUT /api/books/{id}/photo {"name": "<uuid>.jpg", "data": "<base64>"}
func (a *API) uploadPhoto(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(w, r)
	if !ok {
		return
	}
	var in struct {
		Name string `json:"name"`
		Data string `json:"data"`
	}
	// base64 is ~4/3 of the binary size
	if err := json.NewDecoder(http.MaxBytesReader(w, r.Body, maxPhotoBytes*4/3+1024)).Decode(&in); err != nil {
		writeError(w, http.StatusBadRequest, "invalid JSON: "+err.Error())
		return
	}
	if !photoName.MatchString(in.Name) {
		writeError(w, http.StatusBadRequest, "invalid photo name")
		return
	}
	// accept a data URL too ("data:image/jpeg;base64,....")
	if i := strings.Index(in.Data, ","); strings.HasPrefix(in.Data, "data:") && i >= 0 {
		in.Data = in.Data[i+1:]
	}
	img, err := base64.StdEncoding.DecodeString(in.Data)
	if err != nil || len(img) == 0 {
		writeError(w, http.StatusBadRequest, "data must be a base64 encoded image")
		return
	}
	if ct := http.DetectContentType(img); !strings.HasPrefix(ct, "image/") {
		writeError(w, http.StatusBadRequest, "data is not an image ("+ct+")")
		return
	}

	user := userFrom(r).ID
	if _, err := a.store.Get(user, id); errors.Is(err, ErrNotFound) {
		writeError(w, http.StatusNotFound, "book not found")
		return
	} else if err != nil {
		serverError(w, err)
		return
	}
	if err := os.WriteFile(filepath.Join(a.uploadsDir, in.Name), img, 0o644); err != nil {
		serverError(w, err)
		return
	}
	b, previous, err := a.store.SetPhoto(user, id, in.Name)
	if err != nil {
		serverError(w, err)
		return
	}
	if previous != in.Name {
		a.removePhotoFile(previous)
	}
	a.hub.Notify(user, "updated", b)
	writeJSON(w, http.StatusOK, b)
}

func (a *API) removePhotoFile(name string) {
	if name == "" || !photoName.MatchString(name) {
		return
	}
	if err := os.Remove(filepath.Join(a.uploadsDir, name)); err != nil && !errors.Is(err, os.ErrNotExist) {
		log.Printf("remove photo %s: %v", name, err)
	}
}

// ---------- helpers ----------

func decodeJSON(w http.ResponseWriter, r *http.Request, v any) error {
	return json.NewDecoder(http.MaxBytesReader(w, r.Body, 1<<20)).Decode(v)
}

func decodeAndValidate(w http.ResponseWriter, r *http.Request, b *Book) bool {
	if err := decodeJSON(w, r, b); err != nil {
		writeError(w, http.StatusBadRequest, "invalid JSON: "+err.Error())
		return false
	}
	b.Title = strings.TrimSpace(b.Title)
	b.Author = strings.TrimSpace(b.Author)
	errs := map[string]string{}
	if b.Title == "" {
		errs["title"] = "title is required"
	}
	if b.Author == "" {
		errs["author"] = "author is required"
	}
	if b.Year < 0 || b.Year > time.Now().Year()+1 {
		errs["year"] = "year is out of range"
	}
	if b.Pages < 0 {
		errs["pages"] = "pages must be >= 0"
	}
	if b.Rating < 0 || b.Rating > 5 {
		errs["rating"] = "rating must be between 0 and 5"
	}
	if (b.Lat == nil) != (b.Lng == nil) {
		errs["location"] = "lat and lng must be set together"
	} else if b.Lat != nil && (*b.Lat < -90 || *b.Lat > 90 || *b.Lng < -180 || *b.Lng > 180) {
		errs["location"] = "location is out of range"
	}
	if len(errs) > 0 {
		writeJSON(w, http.StatusBadRequest, map[string]any{"error": "validation failed", "fields": errs})
		return false
	}
	return true
}

func pathID(w http.ResponseWriter, r *http.Request) (int64, bool) {
	id, err := strconv.ParseInt(r.PathValue("id"), 10, 64)
	if err != nil || id <= 0 {
		writeError(w, http.StatusBadRequest, "invalid id")
		return 0, false
	}
	return id, true
}

func atoiDefault(s string, def int) int {
	if n, err := strconv.Atoi(s); err == nil {
		return n
	}
	return def
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	err := json.NewEncoder(w).Encode(v)
	if err != nil {
		return
	}
}

func writeError(w http.ResponseWriter, status int, msg string) {
	writeJSON(w, status, map[string]string{"error": msg})
}

func serverError(w http.ResponseWriter, err error) {
	log.Printf("internal error: %v", err)
	writeError(w, http.StatusInternalServerError, "internal server error")
}

// ---------- middleware ----------

func cors(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Access-Control-Allow-Origin", "*")
		w.Header().Set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
		w.Header().Set("Access-Control-Allow-Headers", "Content-Type, Authorization")
		if r.Method == http.MethodOptions {
			w.WriteHeader(http.StatusNoContent)
			return
		}
		next.ServeHTTP(w, r)
	})
}

type statusRecorder struct {
	http.ResponseWriter
	status int
}

func (s *statusRecorder) WriteHeader(code int) {
	s.status = code
	s.ResponseWriter.WriteHeader(code)
}

func logging(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path == "/ws" { // websocket needs the raw writer (Hijacker)
			next.ServeHTTP(w, r)
			return
		}
		start := time.Now()
		rec := &statusRecorder{ResponseWriter: w, status: 200}
		next.ServeHTTP(rec, r)
		log.Printf("%s %s -> %d (%s)", r.Method, r.URL.RequestURI(), rec.status, time.Since(start).Round(time.Microsecond))
	})
}

func (a *API) listGenres(w http.ResponseWriter, r *http.Request) {
	genres, err := a.store.Genres(userFrom(r).ID)
	if err != nil {
		serverError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, genres)
}
