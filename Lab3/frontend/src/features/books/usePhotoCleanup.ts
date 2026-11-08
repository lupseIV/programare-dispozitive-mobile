import { useEffect, useRef } from 'react';
import { deletePhoto } from '../../services/photoStorage';
import { Book } from './book.types';

/**
 * Removes photo files that no book points to once the create / edit page closes.
 *
 * - left without saving: every photo taken on this page is deleted, the original one is kept
 *   (it may still be needed, e.g. by a change waiting in the offline queue)
 * - saved: the photo that was saved is kept, the replaced original and any discarded retakes are deleted
 */
export function usePhotoCleanup(book: Book | undefined) {
    const original = useRef<string | null>(null); // null = book not loaded yet
    const taken = useRef(new Set<string>());
    const savedPhoto = useRef<string | undefined>(undefined);
    const saved = useRef(false);

    const photo = book?.photo || undefined;
    const loaded = book !== undefined;
    useEffect(() => {
        if (!loaded) return;
        if (original.current === null) {
            original.current = photo ?? '';
            return;
        }
        if (photo && photo !== original.current) taken.current.add(photo);
    }, [loaded, photo]);

    useEffect(() => () => {
        const keep = saved.current ? savedPhoto.current : original.current || undefined;
        const unused = [...taken.current];
        if (saved.current && original.current) unused.push(original.current);
        unused.filter(f => f !== keep).forEach(f => void deletePhoto(f));
        taken.current.clear();
    }, []);

    /** call after the book was saved (on the server or in the offline queue) */
    return (book: Book) => {
        saved.current = true;
        savedPhoto.current = book.photo || undefined;
    };
}
