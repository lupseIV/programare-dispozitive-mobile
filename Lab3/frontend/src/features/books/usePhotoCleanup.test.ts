import { renderHook } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { Book, emptyBook } from './book.types';
import { usePhotoCleanup } from './usePhotoCleanup';
import { deletePhoto } from '../../services/photoStorage';

vi.mock('../../services/photoStorage', () => ({ deletePhoto: vi.fn() }));

const withPhoto = (photo: string): Book => ({ ...emptyBook(), id: 1, photo, photoPending: true });
const deleted = () => vi.mocked(deletePhoto).mock.calls.map(c => c[0]).sort();

describe('usePhotoCleanup', () => {
    beforeEach(() => vi.mocked(deletePhoto).mockClear());

    it('deletes photos taken on a create page left without saving', () => {
        const { rerender, unmount } = renderHook(({ book }) => usePhotoCleanup(book), {
            initialProps: { book: emptyBook() },
        });
        rerender({ book: withPhoto('a.jpg') });
        rerender({ book: withPhoto('b.jpg') });
        unmount();
        expect(deleted()).toEqual(['a.jpg', 'b.jpg']);
    });

    it('keeps the saved photo and deletes discarded retakes', () => {
        const { result, rerender, unmount } = renderHook(({ book }) => usePhotoCleanup(book), {
            initialProps: { book: emptyBook() },
        });
        rerender({ book: withPhoto('a.jpg') });
        rerender({ book: withPhoto('b.jpg') });
        result.current(withPhoto('b.jpg'));
        unmount();
        expect(deleted()).toEqual(['a.jpg']);
    });

    it('keeps the original photo when an edit is abandoned', () => {
        const { rerender, unmount } = renderHook(({ book }) => usePhotoCleanup(book), {
            initialProps: { book: undefined as Book | undefined }, // still loading
        });
        rerender({ book: withPhoto('old.jpg') });
        rerender({ book: withPhoto('new.jpg') });
        unmount();
        expect(deleted()).toEqual(['new.jpg']);
    });

    it('deletes the replaced original once the edit is saved', () => {
        const { result, rerender, unmount } = renderHook(({ book }) => usePhotoCleanup(book), {
            initialProps: { book: withPhoto('old.jpg') },
        });
        rerender({ book: withPhoto('new.jpg') });
        result.current(withPhoto('new.jpg'));
        unmount();
        expect(deleted()).toEqual(['old.jpg']);
    });

    it('deletes nothing when the photo did not change', () => {
        const { result, unmount } = renderHook(({ book }) => usePhotoCleanup(book), {
            initialProps: { book: withPhoto('old.jpg') },
        });
        result.current(withPhoto('old.jpg'));
        unmount();
        expect(deleted()).toEqual([]);
    });
});
