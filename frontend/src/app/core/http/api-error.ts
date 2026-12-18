export interface ApiError {
  message: string;
  errors?: Record<string, string>;
}

export function extractApiError(err: any): ApiError {
  const error = err?.error;
  let message = error?.message ?? error?.error ?? 'Ocurrió un error inesperado';

  if (err?.status === 409) {
    message = 'Conflicto: El recurso ya existe o está siendo usado.';
  } else if (err?.status === 429) {
    const retryAfter = err?.headers?.get?.('Retry-After');
    message = retryAfter
      ? `Demasiadas solicitudes. Por favor, intente de nuevo en ${retryAfter} segundos.`
      : 'Demasiadas solicitudes. Por favor, intente de nuevo más tarde.';
  }

  return {
    message,
    errors: error?.errors,
  };
}
