export const CAR_STATUS_LABEL = {
  AVAILABLE: 'Свободен',
  RESERVED: 'Забронирован',
  RENTED: 'Выдан клиенту',
  WASHING: 'На мойке',
  REPAIR: 'На ремонте',
  OUT_OF_SERVICE: 'Снят с эксплуатации',
};

export const CAR_STATUS_VARIANT = {
  AVAILABLE: 'success',
  RESERVED: 'warning',
  RENTED: 'info',
  WASHING: 'secondary',
  REPAIR: 'danger',
  OUT_OF_SERVICE: 'dark',
};

export const CAR_STATUSES = Object.keys(CAR_STATUS_LABEL);

export const BOOKING_STATUS_LABEL = {
  PENDING_PAYMENT: 'Ожидает оплаты',
  CONFIRMED: 'Подтверждено',
  ACTIVE: 'Активно',
  COMPLETED: 'Завершено',
  CANCELLED: 'Отменено',
};

export const BOOKING_STATUS_VARIANT = {
  PENDING_PAYMENT: 'warning',
  CONFIRMED: 'primary',
  ACTIVE: 'info',
  COMPLETED: 'success',
  CANCELLED: 'secondary',
};

export const TRANSACTION_TYPE_LABEL = {
  DEPOSIT: 'Пополнение',
  WITHDRAWAL: 'Списание',
  REFUND: 'Возврат',
};

export const TRANSACTION_TYPE_VARIANT = {
  DEPOSIT: 'success',
  WITHDRAWAL: 'danger',
  REFUND: 'info',
};
