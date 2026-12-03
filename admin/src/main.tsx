import { QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { App } from './app/App';
import './app/styles.css';
import { ToastHost } from './components/ui';
import { queryClient } from './lib/api';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ToastHost>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </ToastHost>
    </QueryClientProvider>
  </StrictMode>,
);
