import { useEffect, useState } from 'react';
import { Container, Row, Col, Form, Card, Button, Badge, Alert, Spinner } from 'react-bootstrap';
import { Link } from 'react-router-dom';
import apiClient, { extractError } from '../api/client.js';

const today = () => new Date().toISOString().slice(0, 10);
const tomorrow = () => {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return d.toISOString().slice(0, 10);
};

export default function CatalogPage() {
  const [filters, setFilters] = useState({
    startDate: today(),
    endDate: tomorrow(),
    manufacturerId: '',
    bodyTypeId: '',
    minPrice: '',
    maxPrice: '',
  });
  const [cars, setCars] = useState([]);
  const [manufacturers, setManufacturers] = useState([]);
  const [bodyTypes, setBodyTypes] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    apiClient.get('/manufacturers').then(({ data }) => setManufacturers(data)).catch(() => {});
    apiClient.get('/body-types').then(({ data }) => setBodyTypes(data)).catch(() => {});
    search();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const search = async (e) => {
    if (e) e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const payload = {
        startDate: filters.startDate,
        endDate: filters.endDate,
        manufacturerId: filters.manufacturerId ? Number(filters.manufacturerId) : null,
        bodyTypeId: filters.bodyTypeId ? Number(filters.bodyTypeId) : null,
        minPrice: filters.minPrice ? Number(filters.minPrice) : null,
        maxPrice: filters.maxPrice ? Number(filters.maxPrice) : null,
      };
      const { data } = await apiClient.post('/cars/search', payload);
      setCars(data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (e) => setFilters({ ...filters, [e.target.name]: e.target.value });

  return (
    <Container>
      <h2 className="mb-4">Найти автомобиль</h2>

      <Card className="mb-4 shadow-sm">
        <Card.Body>
          <Form onSubmit={search}>
            <Row className="g-3">
              <Col md={3}>
                <Form.Label>С даты</Form.Label>
                <Form.Control type="date" name="startDate" value={filters.startDate} onChange={handleChange} required />
              </Col>
              <Col md={3}>
                <Form.Label>По дату</Form.Label>
                <Form.Control type="date" name="endDate" value={filters.endDate} onChange={handleChange} required />
              </Col>
              <Col md={3}>
                <Form.Label>Производитель</Form.Label>
                <Form.Select name="manufacturerId" value={filters.manufacturerId} onChange={handleChange}>
                  <option value="">Все</option>
                  {manufacturers.map((m) => (
                    <option key={m.id} value={m.id}>{m.name}</option>
                  ))}
                </Form.Select>
              </Col>
              <Col md={3}>
                <Form.Label>Тип кузова</Form.Label>
                <Form.Select name="bodyTypeId" value={filters.bodyTypeId} onChange={handleChange}>
                  <option value="">Все</option>
                  {bodyTypes.map((b) => (
                    <option key={b.id} value={b.id}>{b.name}</option>
                  ))}
                </Form.Select>
              </Col>
              <Col md={3}>
                <Form.Label>Цена от (₽/день)</Form.Label>
                <Form.Control type="number" min="0" name="minPrice" value={filters.minPrice} onChange={handleChange} />
              </Col>
              <Col md={3}>
                <Form.Label>Цена до (₽/день)</Form.Label>
                <Form.Control type="number" min="0" name="maxPrice" value={filters.maxPrice} onChange={handleChange} />
              </Col>
              <Col md={6} className="d-flex align-items-end">
                <Button type="submit" variant="primary" className="w-100" disabled={loading}>
                  {loading ? <Spinner size="sm" /> : 'Найти'}
                </Button>
              </Col>
            </Row>
          </Form>
        </Card.Body>
      </Card>

      {error && <Alert variant="danger">{error}</Alert>}

      {loading ? (
        <div className="empty-state"><Spinner /></div>
      ) : cars.length === 0 ? (
        <div className="empty-state">
          <h5>На выбранные даты нет доступных автомобилей</h5>
          <p>Попробуйте изменить фильтры или даты.</p>
        </div>
      ) : (
        <Row className="g-3">
          {cars.map((c) => (
            <Col md={4} key={c.id}>
              <Card className="car-card shadow-sm">
                {c.photo && <Card.Img variant="top" src={c.photo} alt={c.model} />}
                <Card.Body>
                  <Card.Title>{c.manufacturer} {c.model}</Card.Title>
                  <Card.Subtitle className="text-muted mb-2">
                    {c.bodyType} • {c.manufactureYear} г • {c.seats} мест
                  </Card.Subtitle>
                  <div className="mb-2">
                    <Badge bg="info" className="me-1">{c.color}</Badge>
                    <Badge bg="secondary">{c.licensePlate}</Badge>
                  </div>
                  <div className="d-flex justify-content-between align-items-center">
                    <span className="fs-5 fw-bold text-primary">
                      {Number(c.pricePerDay).toLocaleString('ru-RU')} ₽/день
                    </span>
                    <Button as={Link} to={`/cars/${c.id}?from=${filters.startDate}&to=${filters.endDate}`} variant="primary" size="sm">
                      Подробнее
                    </Button>
                  </div>
                </Card.Body>
              </Card>
            </Col>
          ))}
        </Row>
      )}
    </Container>
  );
}
