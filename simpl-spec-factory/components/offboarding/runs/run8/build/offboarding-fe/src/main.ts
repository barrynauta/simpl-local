// Asynchronous boundary required by module federation: the shared libraries are negotiated first.
import('./bootstrap').catch((err) => console.error(err));
