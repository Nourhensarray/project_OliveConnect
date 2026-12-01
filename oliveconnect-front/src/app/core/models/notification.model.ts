export interface NotificationResponse {
  id: string;
  type: string;
  message: string;
  dateEnvoi: string;
  lue: boolean;
  entiteType?: string;
  entiteId?: string;
}
