import { useEffect, useState } from 'react';
import { Container, Table, Badge, Button, Alert, Spinner } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { BOOKING_STATUS_LABEL, BOOKING_STATUS_VARIANT } from '../utils/labels.js';

export default function MyBookingsPage() {
  const { hasRole } = useAuth();
  const isManager = hasRole('MANAGER') || hasRole('ADMIN');

  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const url = isManager ? '/bookings' : '/bookings/my';
      const { data } = await apiClient.get(url);
      setBookings(data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleCancel = async (id) => {
    if (!window.confirm('Отменить бронирование? Сумма вернётся на счёт.')) return;
    setError(null);
    setInfo(null);
    try {
      await apiClient.post(`/bookings/${id}/cancel`);
      setInfo('Бронирование отменено, средства возвращены на счёт');
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const handleComplete = async (id) => {
    if (!window.confirm('Завершить аренду?')) return;
    setError(null);
    setInfo(null);
    try {
      await apiClient.post(`/bookings/${id}/complete`);
      setInfo('Аренда завершена');
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <Container>
      <h2 className="mb-4">{isManager ? 'Все брони' : 'Мои брони'}</h2>
      {info && <Alert variant="success" onClose={() => setInfo(null)} dismissible>{info}</Alert>}
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}

      {loading ? (
        <Spinner />
      ) : bookings.length === 0 ? (
        <div className="empty-state"><h5>Бронирований пока нет</h5></div>
      ) : (
        <div className="table-responsive">
          <Table striped hover>
            <thead>
              <tr>
                <th>#</th>
                <th>Автомобиль</th>
                {isManager && <th>Клиент</th>}
                <th>Даты</th>
                <th>Дней</th>
                <th>Сумма</th>
                <th>Статус</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {bookings.map((b) => (
                <tr key={b.id}>
                  <td>{b.id}</td>
                  <td>
                    {b.carDescription}
                    {b.extras?.length > 0 && (
                      <div className="text-muted small">+ {b.extras.join(', ')}</div>
                    )}
                  </td>
                  {isManager && <td>{b.clientName}</td>}
                  <td>{b.startDate} → {b.endDate}</td>
                  <td>{b.rentalDays}</td>
                  <td>{Number(b.totalAmount).toLocaleString('ru-RU')} ₽</td>
                  <td>
                    <Badge bg={BOOKING_STATUS_VARIANT[b.status] || 'secondary'} className="status-badge">
                      {BOOKING_STATUS_LABEL[b.status] || b.status}
                    </Badge>
                  </td>
                  <td className="text-end">
                    {(b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED') && (
                      <Button size="sm" variant="outline-danger" onClick={() => handleCancel(b.id)}>
                        Отменить
                      </Button>
                    )}
                    {isManager && (b.status === 'CONFIRMED' || b.status === 'ACTIVE') && (
                      <Button size="sm" variant="outline-success" className="ms-1" onClick={() => handleComplete(b.id)}>
                        Завершить
                      </Button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </div>
      )}
    </Container>
  );
}
