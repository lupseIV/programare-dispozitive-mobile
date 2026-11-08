import React, { useEffect, useRef, useState } from 'react';
import {
    IonButton, IonIcon, IonInput, IonItem, IonLabel, IonList, IonRange, IonText, IonTextarea, IonToggle,
} from '@ionic/react';
import { closeCircleOutline, locationOutline } from 'ionicons/icons';
import { Book, hasLocation } from '../book.types';
import { shake } from '../../../theme/animations';
import BookPhoto from './BookPhoto';
import MapPicker from './MapPicker';
import './BookForm.css';

interface Props {
    book: Book;
    onChange: (book: Book) => void;
    error?: string;
}

const BookForm: React.FC<Props> = ({ book, onChange, error }) => {
    const set = <K extends keyof Book>(key: K, value: Book[K]) => onChange({ ...book, [key]: value });
    const [picking, setPicking] = useState(false);
    const errorRef = useRef<HTMLParagraphElement>(null);

    // shake the error each time a new one shows up
    useEffect(() => {
        if (error && errorRef.current) void shake(errorRef.current).play();
    }, [error]);

    return (
        <div className="book-form">
            <BookPhoto book={book} onChange={onChange} />

            {error && <IonText color="danger"><p ref={errorRef} className="book-form__error">{error}</p></IonText>}

            <IonList inset>
                <IonItem>
                    <IonInput label="Title" labelPlacement="stacked" value={book.title}
                              onIonInput={e => set('title', e.detail.value ?? '')} />
                </IonItem>
                <IonItem>
                    <IonInput label="Author" labelPlacement="stacked" value={book.author}
                              onIonInput={e => set('author', e.detail.value ?? '')} />
                </IonItem>
                <IonItem>
                    <IonInput label="Genre" labelPlacement="stacked" value={book.genre}
                              onIonInput={e => set('genre', e.detail.value ?? '')} />
                </IonItem>
                <IonItem>
                    <IonInput label="Year" labelPlacement="stacked" type="number" value={book.year}
                              onIonInput={e => set('year', Number(e.detail.value) || 0)} />
                </IonItem>
                <IonItem>
                    <IonInput label="Pages" labelPlacement="stacked" type="number" value={book.pages}
                              onIonInput={e => set('pages', Number(e.detail.value) || 0)} />
                </IonItem>
                <IonItem>
                    <IonToggle checked={book.read} onIonChange={e => set('read', e.detail.checked)}>
                        Read
                    </IonToggle>
                </IonItem>
                <IonItem>
                    <IonLabel className="book-form__rating-label">Rating: {book.rating || '–'}</IonLabel>
                    <IonRange min={0} max={5} step={1} snaps ticks value={book.rating}
                              onIonChange={e => set('rating', e.detail.value as number)} />
                </IonItem>
                <IonItem>
                    <IonIcon slot="start" icon={locationOutline} color={hasLocation(book) ? 'primary' : 'medium'} />
                    <IonLabel>
                        <h3>Location</h3>
                        <p>{hasLocation(book) ? `${book.lat.toFixed(5)}, ${book.lng.toFixed(5)}` : 'No location'}</p>
                    </IonLabel>
                    {hasLocation(book) && (
                        <IonButton slot="end" fill="clear" color="medium" aria-label="Remove location"
                                   onClick={() => onChange({ ...book, lat: null, lng: null })}>
                            <IonIcon slot="icon-only" icon={closeCircleOutline} />
                        </IonButton>
                    )}
                    <IonButton slot="end" fill="outline" onClick={() => setPicking(true)}>
                        Pick on map
                    </IonButton>
                </IonItem>
                <IonItem>
                    <IonTextarea label="Notes" labelPlacement="stacked" autoGrow value={book.notes}
                                 onIonInput={e => set('notes', e.detail.value ?? '')} />
                </IonItem>
            </IonList>

            <MapPicker
                isOpen={picking}
                initial={hasLocation(book) ? [book.lat, book.lng] : undefined}
                onClose={() => setPicking(false)}
                onPick={(lat, lng) => {
                    onChange({ ...book, lat, lng });
                    setPicking(false);
                }}
            />
        </div>
    );
};

export default BookForm;
