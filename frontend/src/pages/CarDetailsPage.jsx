import { useEffect, useState, useMemo } from 'react';
import { useParams, useSearchParams, useNavigate, Link } from 'react-router-dom';
import { Container, Row, Col, Card, Button, Alert, Form, Spinner, Badge, ListGroup } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { CAR_STATUS_LABEL, CAR_STATUS_VARIANT } from '../utils/labels.js';

const today = () => new Date().toISOString().slice(0, 10);
const tomorrow = () => {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return d.toISOString().slice(0, 10);
};

const daysBetween = (from, to) => {
  if (!from || !to) return 0;
  const a = new Date(from);
  const b = new Date(to);
  return Math.max(0, Math.round((b - a) / (1000 * 60 * 60 * 24)) + 1);
};

export default function CarDetailsPage() {
  const { id } = useParams();
  const [params] = useSearchParams();
  const { user, hasRole } = useAuth();
  const navigate = useNavigate();

  const [car, setCar] = useState(null);
  const [extras, setExtras] = useState([]);
  const [account, setAccount] = useState(null);
  const [startDate, setStartDate] = useState(params.get('from') || today());
  const [endDate, setEndDate] = useState(params.get('to') || tomorrow());
  const [selectedExtras, setSelectedExtras] = useState([]);
  const [error, setError] = useState(null);
  const [success, setSuccess] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    apiClient.get(`/cars/${id}`).then(({ data }) => setCar(data)).catch((e) => setError(extractError(e)));
    apiClient.get('/extra-services').then(({ data }) => setExtras(data)).catch(() => {});
    if (user && hasRole('CLIENT')) {
      apiClient.get('/account/me').then(({ data }) => setAccount(data)).catch(() => {});
    }
  }, [id, user, hasRole]);

  const rentalDays = useMemo(() => daysBetween(startDate, endDate), [startDate, endDate]);
  const extrasPerDay = useMemo(
    () => selectedExtras.reduce((acc, exId) => {
      const e = extras.find((x) => x.id === exId);
      return acc + (e ? Number(e.pricePerDay) : 0);
    }, 0),
    [selectedExtras, extras]
  );
  const total = useMemo(() => {
    if (!car) return 0;
    return (Number(car.pricePerDay) + extrasPerDay) * rentalDays;
  }, [car, extrasPerDay, rentalDays]);

  const toggleExtra = (id) => {
    setSelectedExtras((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleBooking = async () => {
    setError(null);
    setSuccess(null);
    if (!user) {
      navigate('/login', { state: { from: { pathname: `/cars/${id}` } } });
      return;
    }
    if (!hasRole('CLIENT')) {
      setError('Бронировать может только клиент');
      return;
    }
    if (rentalDays === 0) {
      setError('Некорректный диапазон дат');
      return;
    }
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/bookings', {
        carId: Number(id),
        startDate,
        endDate,
        extraServiceIds: selectedExtras,
      });
      setSuccess(`Бронирование #${data.id} оформлено. Итог: ${Number(data.totalAmount).toLocaleString('ru-RU')} ₽`);
      if (user && hasRole('CLIENT')) {
        const { data: acc } = await apiClient.get('/account/me');
        setAccount(acc);
      }
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (!car) {
    return (
      <Container>
        {error ? <Alert variant="danger">{error}</Alert> : <Spinner />}
      </Container>
    );
  }

  return (
    <Container>
      <Button variant="link" as={Link} to="/" className="ps-0">← К каталогу</Button>
      <Row className="g-4 mt-1">
        <Col md={6}>
          <Card className="shadow-sm">
            {car.photo && <Card.Img variant="top" src={car.photo} />}
            <Card.Body>
              <Card.Title as="h3">{car.manufacturer} {car.model}</Card.Title>
              <p className="text-muted">{car.bodyType} • {car.manufactureYear} г.</p>
              <ListGroup variant="flush">
                <ListGroup.Item><strong>Цвет:</strong> {car.color}</ListGroup.Item>
                <ListGroup.Item><strong>Гос. номер:</strong> {car.licensePlate}</ListGroup.Item>
                <ListGroup.Item><strong>Мест:</strong> {car.seats}</ListGroup.Item>
                <ListGroup.Item><strong>Пробег:</strong> {car.mileageKm ?? '—'} км</ListGroup.Item>
                <ListGroup.Item>
                  <strong>Статус:</strong>{' '}
                  <Badge bg={CAR_STATUS_VARIANT[car.currentStatus] || 'secondary'}>
                    {CAR_STATUS_LABEL[car.currentStatus] || car.currentStatus}
                  </Badge>
                </ListGroup.Item>
                <ListGroup.Item><strong>Цена:</strong> {Number(car.pricePerDay).toLocaleString('ru-RU')} ₽/день</ListGroup.Item>
              </ListGroup>
            </Card.Body>
          </Card>
        </Col>

        {!hasRole('ADMIN') && (
        <Col md={6}>
          <Card className="shadow-sm">
            <Card.Body>
              <Card.Title as="h4">Бронирование</Card.Title>

              {success && <Alert variant="success">{success}</Alert>}
              {error && <Alert variant="danger">{error}</Alert>}

              <Row>
                <Col xs={6}>
                  <Form.Group className="mb-3">
                    <Form.Label>С даты</Form.Label>
                    <Form.Control type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
                  </Form.Group>
                </Col>
                <Col xs={6}>
                  <Form.Group className="mb-3">
                    <Form.Label>По дату</Form.Label>
                    <Form.Control type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
                  </Form.Group>
                </Col>
              </Row>

              <Form.Group className="mb-3">
                <Form.Label>Дополнительные услуги</Form.Label>
                {extras.map((e) => (
                  <Form.Check
                    key={e.id}
                    type="checkbox"
                    id={`extra-${e.id}`}
                    label={`${e.name} (+${Number(e.pricePerDay)} ₽/день) — ${e.description ?? ''}`}
                    checked={selectedExtras.includes(e.id)}
                    onChange={() => toggleExtra(e.id)}
                  />
                ))}
              </Form.Group>

              <ListGroup className="mb-3">
                <ListGroup.Item className="d-flex justify-content-between">
                  <span>Базовая ставка × {rentalDays} дн.</span>
                  <span>{(Number(car.pricePerDay) * rentalDays).toLocaleString('ru-RU')} ₽</span>
                </ListGroup.Item>
                <ListGroup.Item className="d-flex justify-content-between">
                  <span>Доп. услуги × {rentalDays} дн.</span>
                  <span>{(extrasPerDay * rentalDays).toLocaleString('ru-RU')} ₽</span>
                </ListGroup.Item>
                <ListGroup.Item className="d-flex justify-content-between fw-bold">
                  <span>Итого</span>
                  <span>{total.toLocaleString('ru-RU')} ₽</span>
                </ListGroup.Item>
                {account && (
                  <ListGroup.Item className="d-flex justify-content-between">
                    <span>На счёте</span>
                    <span className={Number(account.balance) >= total ? 'text-success' : 'text-danger'}>
                      {Number(account.balance).toLocaleString('ru-RU')} ₽
                    </span>
                  </ListGroup.Item>
                )}
              </ListGroup>

              <Button variant="primary" className="w-100" onClick={handleBooking} disabled={submitting}>
                {submitting ? 'Бронируем…' : `Забронировать за ${total.toLocaleString('ru-RU')} ₽`}
              </Button>

              {!user && (
                <Form.Text className="d-block mt-2 text-muted">
                  Для бронирования нужно <Link to="/login">войти</Link>
                </Form.Text>
              )}
              {user && account && Number(account.balance) < total && (
                <Form.Text className="d-block mt-2 text-danger">
                  Недостаточно средств. <Link to="/account">Пополнить счёт</Link>
                </Form.Text>
              )}
            </Card.Body>
          </Card>
        </Col>
        )}
      </Row>
    </Container>
  );
}
