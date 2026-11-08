export interface Book {
    id?: number;
    title: string;
    author: string;
    genre: string;
    year: number;
    pages: number;
    read: boolean;
    rating: number; // 0..5
    notes: string;
    /** file name of the photo ('' = none); the same name is used on the device and on the server */
    photo?: string;
    /** where the book is located, null when not set */
    lat?: number | null;
    lng?: number | null;
    createdAt?: string;
    updatedAt?: string;
    version?: number;
    /** client-only: this book has changes that were not sent to the server yet */
    pendingSync?: boolean;
    /** client-only: the photo is saved on this device but not uploaded yet */
    photoPending?: boolean;
}

export interface BookEvent {
    type: 'created' | 'updated' | 'deleted';
    payload: Book;
}

export interface BookPage {
    items: Book[];
    total: number;
    page: number;
    size: number;
}

export type ReadFilter = 'all' | 'read' | 'unread';

export interface BookFilters {
    q: string;
    read: ReadFilter;
    genre: string; // '' = any
}

export const emptyBook = (): Book => ({
    title: '',
    author: '',
    genre: '',
    year: new Date().getFullYear(),
    pages: 0,
    read: false,
    rating: 0,
    notes: '',
    photo: '',
    lat: null,
    lng: null,
});

export const hasLocation = (b: Book): b is Book & { lat: number; lng: number } =>
    typeof b.lat === 'number' && typeof b.lng === 'number';

/** books created while offline get a negative temporary id until the server assigns a real one */
export const isLocalId = (id?: number) => id !== undefined && id < 0;

export function matchesFilters(b: Book, f: BookFilters): boolean {
    const q = f.q.trim().toLowerCase();
    if (q && !(b.title + ' ' + b.author).toLowerCase().includes(q)) return false;
    if (f.read !== 'all' && b.read !== (f.read === 'read')) return false;
    return !f.genre || b.genre === f.genre;
}
