import React, { useEffect, useState } from 'react';
import { IonButton, IonIcon, IonSpinner, IonText } from '@ionic/react';
import { mapOutline } from 'ionicons/icons';
import { Book, hasLocation } from '../book.types';
import { saveBook, selectBookById } from '../booksSlice';
import { useAppDispatch, useAppSelector } from '../../../store/hooks';
import { notify } from '../../../store/slices/liveSlice';
import { http } from '../../../services/http';
import { errorMessage } from '../../../utils/errorMessage';
import BookForm from './BookForm';
import BookMap from './BookMap';
import { usePhotoCleanup } from '../usePhotoCleanup';
import DeleteBookButton from './DeleteBookButton';
import './EditBook.css';

interface Props {
    bookId: number;
    onDone: () => void;
}

const EditBook: React.FC<Props> = ({ bookId, onDone }) => {
    const dispatch = useAppDispatch();
    const [book, setBook] = useState<Book>();
    const [loadError, setLoadError] = useState<unknown>();
    const [saving, setSaving] = useState(false);
    const [saveError, setSaveError] = useState<unknown>();
    const [showMap, setShowMap] = useState(false);
    const markSaved = usePhotoCleanup(book);

    // the list may not contain this book (other page, deep link): then ask the server
    const known = useAppSelector(selectBookById(bookId));
    useEffect(() => {
        if (!book && known) setBook(known);
    }, [book, known]);
    useEffect(() => {
        if (known || book || bookId < 0) return;
        http<Book>(`/books/${bookId}`).then(setBook, setLoadError);
    }, [bookId, known, book]);

    const save = async () => {
        if (!book) return;
        setSaving(true);
        setSaveError(undefined);
        try {
            const savedLocally = await dispatch(saveBook(book)).unwrap();
            markSaved(book);
            if (savedLocally) dispatch(notify('Saved on this device - will be sent when the server is reachable'));
            onDone();
        } catch (e) {
            setSaveError(e);
            setSaving(false);
        }
    };

    if (loadError) return <IonText color="danger"><p>{errorMessage(loadError)}</p></IonText>;
    if (!book) return <div className="edit-book__loading"><IonSpinner /></div>;

    return (
        <>
            <BookForm book={book} onChange={setBook} error={errorMessage(saveError)} />

            <div className="edit-book__actions">
                {hasLocation(book) && (
                    <IonButton expand="block" fill="outline" onClick={() => setShowMap(true)}>
                        <IonIcon slot="start" icon={mapOutline} />
                        Show on map
                    </IonButton>
                )}
                <IonButton expand="block" onClick={save} disabled={saving}>
                    Save
                </IonButton>
                <DeleteBookButton book={book} onDeleted={onDone} />
            </div>

            <BookMap isOpen={showMap} title={book.title || 'Location'} books={[book]} onClose={() => setShowMap(false)} />
        </>
    );
};

export default EditBook;
