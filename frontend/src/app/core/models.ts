/** Types échangés avec l'API REST du backend (adaptateurs web). */

export type Role = 'HIKER' | 'ORGANIZER' | 'ADMIN';

export interface Account {
  email: string;
  roles: Role[];
}

export interface HikeSummary {
  hikeId: string;
  title: string;
  trailName: string;
  startDateTime: string;
  difficulty: string;
  organizerName: string;
  remainingPlaces: number;
  suitableForHiker: boolean | null;
}

export interface HikeFilters {
  trailName?: string;
  date?: string;
  difficulty?: string;
}

export interface SignUpResponse {
  status: 'CONFIRMEE' | 'EN_ATTENTE';
  waitlistPosition: number | null;
}

export interface MyRegistration {
  hikeId: string;
  title: string;
  trailName: string;
  startDateTime: string;
  registrationDeadline: string;
  status: 'CONFIRMEE' | 'EN_ATTENTE';
  waitlistPosition: number | null;
  cancellable: boolean;
}

export interface RegisterHikerRequest {
  invitationCode: string;
  email: string;
  password: string;
  fullName: string;
  phone: string;
  address: string;
  birthDate: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: string;
  waiverAccepted: boolean;
  guardianName: string | null;
}

export interface ApiError {
  message: string;
}

/** Extrait le message d'erreur renvoyé par le backend. */
export function errorMessage(error: unknown): string {
  const body = (error as { error?: ApiError; status?: number })?.error;
  if (body && typeof body === 'object' && 'message' in body) return body.message;
  const status = (error as { status?: number })?.status;
  if (status === 0) return 'Le serveur est injoignable.';
  if (status === 401) return 'Veuillez vous connecter.';
  if (status === 403) return 'Accès refusé.';
  return 'Une erreur est survenue.';
}
