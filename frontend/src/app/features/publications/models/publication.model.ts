export type PublicationStatus = 'DRAFT' | 'PUBLISHED' | 'PAUSED' | 'CLOSED' | 'ARCHIVED';

export interface Publication {
  readonly id: number;
  readonly title: string;
  readonly description: string;
  readonly price: number | null;
  readonly status: PublicationStatus;
  readonly categoryId: number;
  readonly categoryName: string;
  readonly municipalityCode: string;
  readonly municipalityName: string;
  readonly ownerId: number;
  readonly ownerName: string;
  readonly ownerPhone: string | null;
  readonly ownerWhatsapp: string | null;
  readonly publishedAt: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly version: number;
  readonly imageUrl?: string;
}

export interface PublicationPage {
  readonly content: Publication[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
  readonly first: boolean;
  readonly last: boolean;
}

export interface PublicationImage {
  readonly id: number;
  readonly publicationId: number;
  readonly contentType: string;
  readonly sizeBytes: number;
  readonly sortOrder: number;
  readonly url: string;
  readonly createdAt: string;
}

export interface CreatePublicationRequest {
  title: string;
  description: string;
  price?: number | null;
  categoryId: number;
  municipalityCode: string;
}

export interface UpdatePublicationRequest {
  title: string;
  description: string;
  price?: number | null;
  categoryId: number;
  municipalityCode: string;
  version: number;
}

export interface PublicationStatusRequest {
  status: PublicationStatus;
  version: number;
}

export interface CatalogCriteria {
  page?: number;
  size?: number;
  q?: string;
  categoryId?: number;
  municipalityCode?: string;
  minPrice?: number;
  maxPrice?: number;
  sort?: 'recent' | 'price_asc' | 'price_desc';
}
