import { Animation, AnimationBuilder, createAnimation } from '@ionic/react';

// ---------- component animations (played on demand) ----------

/** photo appearing after it was taken / loaded */
export const popIn = (el: Element) =>
    createAnimation()
        .addElement(el)
        .duration(450)
        .easing('cubic-bezier(0.34, 1.56, 0.64, 1)') // slight overshoot
        .fromTo('transform', 'scale(0.6)', 'scale(1)')
        .fromTo('opacity', '0', '1');

/** "no" shake, e.g. on a save error */
export const shake = (el: Element) =>
    createAnimation()
        .addElement(el)
        .duration(450)
        .keyframes([
            { offset: 0, transform: 'translateX(0)' },
            { offset: 0.2, transform: 'translateX(-10px)' },
            { offset: 0.4, transform: 'translateX(10px)' },
            { offset: 0.6, transform: 'translateX(-6px)' },
            { offset: 0.8, transform: 'translateX(6px)' },
            { offset: 1, transform: 'translateX(0)' },
        ]);

/** draws attention to a status change */
export const pulse = (el: Element) =>
    createAnimation()
        .addElement(el)
        .duration(600)
        .iterations(2)
        .keyframes([
            { offset: 0, transform: 'scale(1)' },
            { offset: 0.5, transform: 'scale(1.25)' },
            { offset: 1, transform: 'scale(1)' },
        ]);

/** list rows sliding in, staggered by their position */
export const slideIn = (el: Element, index: number) =>
    createAnimation()
        .addElement(el)
        .duration(350)
        .delay(Math.min(index, 10) * 40)
        .easing('ease-out')
        .fromTo('transform', 'translateX(40px)', 'translateX(0)')
        .fromTo('opacity', '0', '1');

// ---------- overrides of Ionic's built-in animations ----------

interface TransitionOptions {
    enteringEl: HTMLElement;
    leavingEl?: HTMLElement;
    direction?: 'forward' | 'back';
}

/**
 * Replaces the default page transition (set with setupIonicReact({ navAnimation })).
 * Forward: the new page rises and fades in while the old one shrinks back.
 * Back: the reverse movement.
 */
export const pageTransition: AnimationBuilder = (_baseEl: HTMLElement, opts: TransitionOptions): Animation => {
    const back = opts.direction === 'back';

    const entering = createAnimation()
        .addElement(opts.enteringEl)
        .beforeRemoveClass('ion-page-invisible') // Ionic hides new pages until their transition starts
        .fromTo('opacity', '0', '1')
        .fromTo('transform', back ? 'scale(0.92)' : 'translateY(48px)', 'none');

    const root = createAnimation()
        .duration(380)
        .easing('cubic-bezier(0.2, 0.8, 0.2, 1)')
        .addAnimation(entering);

    if (opts.leavingEl) {
        root.addAnimation(
            createAnimation()
                .addElement(opts.leavingEl)
                .fromTo('opacity', '1', '0')
                .fromTo('transform', 'none', back ? 'translateY(48px)' : 'scale(0.92)'),
        );
    }
    return root;
};

/** Replaces the default (slide up) modal animation: the modal zooms in from the center. */
export const modalEnter: AnimationBuilder = (baseEl: HTMLElement): Animation => {
    const root = baseEl.shadowRoot!;

    const backdrop = createAnimation()
        .addElement(root.querySelector('ion-backdrop')!)
        .fromTo('opacity', '0.01', 'var(--backdrop-opacity)');

    const wrapper = createAnimation()
        .addElement(root.querySelector('.modal-wrapper')!)
        .keyframes([
            { offset: 0, opacity: '0', transform: 'scale(0.5) rotate(-3deg)' },
            { offset: 0.7, opacity: '1', transform: 'scale(1.03) rotate(0)' },
            { offset: 1, opacity: '1', transform: 'scale(1)' },
        ]);

    return createAnimation()
        .addElement(baseEl)
        .easing('ease-out')
        .duration(400)
        .addAnimation([backdrop, wrapper]);
};

export const modalLeave: AnimationBuilder = (baseEl: HTMLElement) => modalEnter(baseEl).direction('reverse');
