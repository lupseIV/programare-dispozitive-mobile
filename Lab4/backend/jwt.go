package main

import (
	"crypto/hmac"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"strconv"
	"strings"
	"time"
)

// Minimal HS256 JSON Web Token implementation (RFC 7519), standard library only.
// A token looks like  base64url(header).base64url(claims).base64url(HMAC-SHA256 signature)

type jwtClaims struct {
	Sub      string `json:"sub"`      // user id
	Username string `json:"username"` // convenience for clients
	Iat      int64  `json:"iat"`      // issued at (unix seconds)
	Exp      int64  `json:"exp"`      // expires at (unix seconds)
}

var b64 = base64.RawURLEncoding

// jwtHeader is constant: we only ever issue and accept HS256.
var jwtHeader = b64.EncodeToString([]byte(`{"alg":"HS256","typ":"JWT"}`))

func signJWT(secret []byte, u User, ttl time.Duration) (string, error) {
	now := time.Now()
	claims, err := json.Marshal(jwtClaims{
		Sub:      strconv.FormatInt(u.ID, 10),
		Username: u.Username,
		Iat:      now.Unix(),
		Exp:      now.Add(ttl).Unix(),
	})
	if err != nil {
		return "", err
	}
	unsigned := jwtHeader + "." + b64.EncodeToString(claims)
	return unsigned + "." + b64.EncodeToString(hmacSHA256(secret, unsigned)), nil
}

// parseJWT checks the signature and the expiry and returns the user the token was issued to.
func parseJWT(secret []byte, token string) (User, error) {
	parts := strings.Split(token, ".")
	if len(parts) != 3 {
		return User{}, ErrUnauthorized
	}
	// rejecting any other header also rules out the "alg":"none" attack
	if parts[0] != jwtHeader {
		return User{}, ErrUnauthorized
	}
	sig, err := b64.DecodeString(parts[2])
	if err != nil || !hmac.Equal(sig, hmacSHA256(secret, parts[0]+"."+parts[1])) {
		return User{}, ErrUnauthorized
	}
	raw, err := b64.DecodeString(parts[1])
	if err != nil {
		return User{}, ErrUnauthorized
	}
	var c jwtClaims
	if err := json.Unmarshal(raw, &c); err != nil {
		return User{}, ErrUnauthorized
	}
	if time.Now().Unix() >= c.Exp {
		return User{}, errors.Join(ErrUnauthorized, errors.New("token expired"))
	}
	id, err := strconv.ParseInt(c.Sub, 10, 64)
	if err != nil || id <= 0 {
		return User{}, ErrUnauthorized
	}
	return User{ID: id, Username: c.Username}, nil
}

func hmacSHA256(secret []byte, data string) []byte {
	m := hmac.New(sha256.New, secret)
	m.Write([]byte(data))
	return m.Sum(nil)
}
