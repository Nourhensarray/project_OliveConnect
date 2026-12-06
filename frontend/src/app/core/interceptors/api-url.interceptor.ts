import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../../environments/environment';

export const apiUrlInterceptor: HttpInterceptorFn = (req, next) => {
  if (/^https?:\/\//i.test(req.url)) {
    return next(req);
  }

  if (req.url === '/api' || req.url.startsWith('/api/')) {
    const apiUrl = environment.apiUrl.replace(/\/+$/, '').replace(/\/api$/, '');
    if (apiUrl) {
      req = req.clone({
        url: `${apiUrl}${req.url}`,
      });
    }
  }

  return next(req);
};
