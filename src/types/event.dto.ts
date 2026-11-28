export interface EventDto {
  id: string;
  clubId: string;
  clubName: string;
  title: string;
  description: string;
  location: string;
  startsAtMillis: number;
  attendeeCount: number;
  isAttending: boolean;
  isVerified: boolean;
  isMine: boolean;
  createdAtMillis: number;
}

export interface EventListResponse {
  items: EventDto[];
}
