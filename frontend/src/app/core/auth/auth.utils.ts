
import { HttpErrorResponse } from '@angular/common/http';
import { ErrorResponse} from './auth.models'

export function readBackendError(error: HttpErrorResponse): ErrorResponse | null {
  if (error.error && typeof error.error === 'object' && 'message' in error.error) {
    return error.error as ErrorResponse;
  }
  return null;
}