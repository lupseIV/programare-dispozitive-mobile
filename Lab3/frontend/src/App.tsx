import { IonApp, setupIonicReact } from '@ionic/react';
import { Provider } from 'react-redux';
import { store } from './store';
import AppRoutes from './routes/AppRoutes';

import '@ionic/react/css/core.css';

import '@ionic/react/css/normalize.css';
import '@ionic/react/css/structure.css';
import '@ionic/react/css/typography.css';

import '@ionic/react/css/padding.css';
import '@ionic/react/css/float-elements.css';
import '@ionic/react/css/text-alignment.css';
import '@ionic/react/css/text-transformation.css';
import '@ionic/react/css/flex-utils.css';
import '@ionic/react/css/display.css';

import '@ionic/react/css/palettes/dark.system.css';

/* Theme variables */
import './theme/variables.css';

/* map tiles, marker icons */
import './components/map/leafletSetup';
import { pageTransition } from './theme/animations';

// replace Ionic's default page transition with our own
setupIonicReact({ navAnimation: pageTransition });

const App: React.FC = () => (
    <Provider store={store}>
        <IonApp>
            <AppRoutes />
        </IonApp>
    </Provider>
);

export default App;