// // Server entry point for Angular Universal SSR
// // This file is available but not used by default - the app runs client-side only

// import express from 'express';
// import path from 'path';

// const app = express();
// const port = process.env['PORT'] || 4200;
// const distFolder = path.join(__dirname, '..', '..', '..', 'dist', 'frontend', 'browser');

// // Serve static assets
// app.use(express.static(distFolder, { maxAge: '1d' }));

// // Render Angular HTML on all routes (SSR fallback)
// app.get('*', (req, res) => {
//   res.sendFile(path.join(distFolder, 'index.html'));
// });

// app.listen(port, () => {
//   console.log(`Express SSR server listening on http://localhost:${port}`);
// });