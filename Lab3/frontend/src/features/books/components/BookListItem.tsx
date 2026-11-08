import React, { useEffect, useRef } from 'react';
import { IonIcon, IonItem, IonLabel, IonNote, IonThumbnail } from '@ionic/react';
import { checkmarkCircle, cloudOfflineOutline, ellipseOutline, locationOutline } from 'ionicons/icons';
import { Book, hasLocation } from '../book.types';
import { usePhotoSrc } from '../usePhotoSrc';
import { slideIn } from '../../../theme/animations';
import './BookListItem.css';

interface Props {
    book: Book;
    /** position in the list, used to stagger the entrance animation */
    index?: number;
}

const BookListItem: React.FC<Props> = ({ book, index = 0 }) => {
    const photo = usePhotoSrc(book.photo);
    const ref = useRef<HTMLIonItemElement>(null);

    // rows slide in once, when they first appear (initial load, next page, new book)
    useEffect(() => {
        if (ref.current) void slideIn(ref.current, index).play();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    return (
        <IonItem ref={ref} className="book-list-item" routerLink={`/books/${book.id}`} detail>
            {photo ? (
                <IonThumbnail slot="start" className="book-list-item__thumb">
                    <img src={photo} alt="" />
                </IonThumbnail>
            ) : (
                <IonIcon
                    slot="start"
                    icon={book.read ? checkmarkCircle : ellipseOutline}
                    color={book.read ? 'success' : 'medium'}
                />
            )}
            <IonLabel>
                <h2>{book.title}</h2>
                <p>
                    {photo && (book.read ? '✓ ' : '')}
                    {book.author} · {book.year}
                    {hasLocation(book) && <IonIcon className="book-list-item__pin" icon={locationOutline} aria-label="Has a location" />}
                </p>
            </IonLabel>
            {book.pendingSync && (
                <IonIcon slot="end" icon={cloudOfflineOutline} color="warning" aria-label="Not sent to the server yet" />
            )}
            {book.genre && <IonNote slot="end" className="book-list-item__genre">{book.genre}</IonNote>}
        </IonItem>
    );
};

export default BookListItem;
