export interface Publication {
  readonly id: number;
  readonly title: string;
  readonly description: string;
  readonly price: number;
  readonly status: 'PUBLISHED';
  readonly categoryId: number;
  readonly categoryName: string;
  readonly municipalityCode: string;
  readonly municipalityName: string;
  readonly ownerId: number;
  readonly ownerName: string;
  readonly publishedAt: string;
  readonly imageUrl?: string;
}

export interface PublicationPage {
  readonly content: Publication[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export interface PublicationImage {
  readonly id: number;
  readonly publicationId: number;
  readonly url: string;
  readonly sortOrder: number;
}
