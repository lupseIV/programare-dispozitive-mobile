import React, { useEffect, useRef } from 'react';
import { IonBadge } from '@ionic/react';
import { useAppSelector } from '../../store/hooks';
import { pulse } from '../../theme/animations';
import './ConnectionBadge.css';

/** whether the device has internet access */
const ConnectionBadge: React.FC = () => {
    const online = useAppSelector(s => s.live.online);
    const ref = useRef<HTMLIonBadgeElement>(null);
    const first = useRef(true);

    // pulse whenever the connection changes (not on the first render)
    useEffect(() => {
        if (first.current) {
            first.current = false;
            return;
        }
        if (ref.current) void pulse(ref.current).play();
    }, [online]);

    return (
        <IonBadge ref={ref} className="connection-badge" color={online ? 'success' : 'danger'}>
            {online ? 'online' : 'offline'}
        </IonBadge>
    );
};

export default ConnectionBadge;
