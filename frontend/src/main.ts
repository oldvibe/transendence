
import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

bootstrapApplication(App, appConfig)
  .catch(() => {

    document.body.innerHTML = `
      <main class="w-full h-screen flex flex-col items-center justify-center">
        <h1>Unable to start AtlasMatch</h1>
        <p>
          Something went wrong while starting the application.
          Please refresh the page or try again later.
        </p>
        <button
          class="mt-4 px-4 py-2 bg-brand-green text-white rounded hover:bg-brand-green-dark"
          onclick="location.reload()">Reload application</button>
      </main>
    `;
  });