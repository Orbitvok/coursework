import { useEffect, useState } from 'react';
import { Container, Row, Col, Form, Button, Card, Alert, Spinner, Table } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';

const firstOfMonth = () => {
  const d = new Date();
  d.setDate(1);
  return d.toISOString().slice(0, 10);
};

const today = () => new Date().toISOString().slice(0, 10);

export default function AnalyticsPage() {
  const [from, setFrom] = useState(firstOfMonth());
  const [to, setTo] = useState(today());
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const load = async (e) => {
    if (e) e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      const { data } = await apiClient.get('/analytics/report', {
        params: { from, to },
      });
      setReport(data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const exportFile = async (format) => {
    try {
      const { data, headers } = await apiClient.get(`/analytics/report/export/${format}`, {
        params: { from, to },
        responseType: 'blob',
      });
      const blob = new Blob([data], { type: headers['content-type'] });
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `report.${format === 'excel' ? 'xlsx' : 'pdf'}`;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      setError(extractError(err));
    }
  };

  return (
    <Container>
      <h2 className="mb-4">Аналитика и отчёты</h2>
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}

      <Card className="shadow-sm mb-4">
        <Card.Body>
          <Form onSubmit={load}>
            <Row className="g-3 align-items-end">
              <Col md={3}>
                <Form.Label>С даты</Form.Label>
                <Form.Control type="date" value={from} onChange={(e) => setFrom(e.target.value)} required />
              </Col>
              <Col md={3}>
                <Form.Label>По дату</Form.Label>
                <Form.Control type="date" value={to} onChange={(e) => setTo(e.target.value)} required />
              </Col>
              <Col md={2}>
                <Button type="submit" variant="primary" className="w-100" disabled={loading}>
                  {loading ? <Spinner size="sm" /> : 'Обновить'}
                </Button>
              </Col>
              <Col md={2}>
                <Button variant="success" className="w-100" onClick={() => exportFile('excel')}>Excel</Button>
              </Col>
              <Col md={2}>
                <Button variant="danger" className="w-100" onClick={() => exportFile('pdf')}>PDF</Button>
              </Col>
            </Row>
          </Form>
        </Card.Body>
      </Card>

      {loading && <Spinner />}

      {!loading && report && (
        <>
          <p className="text-muted">Период: <strong>{report.period}</strong></p>

          <Row className="g-3 mb-4">
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Общая выручка</div>
                <div className="stat-value">{Number(report.totalRevenue).toLocaleString('ru-RU')} ₽</div>
              </div>
            </Col>
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Коэффициент загрузки</div>
                <div className="stat-value">{report.utilizationRate}%</div>
              </div>
            </Col>
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Всего бронирований</div>
                <div className="stat-value">{report.totalBookings}</div>
              </div>
            </Col>
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Активные</div>
                <div className="stat-value">{report.activeBookings}</div>
              </div>
            </Col>
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Завершённые</div>
                <div className="stat-value">{report.completedBookings}</div>
              </div>
            </Col>
            <Col md={4}>
              <div className="stat-card">
                <div className="stat-label">Средняя длительность аренды</div>
                <div className="stat-value">{report.averageRentalDays} дн.</div>
              </div>
            </Col>
          </Row>

          <h4>Топ автомобилей</h4>
          {report.topCars.length === 0 ? (
            <div className="empty-state">Нет данных за выбранный период</div>
          ) : (
            <Table striped hover>
              <thead>
                <tr>
                  <th>#</th>
                  <th>Автомобиль</th>
                  <th className="text-end">Бронирований</th>
                </tr>
              </thead>
              <tbody>
                {report.topCars.map((c, idx) => (
                  <tr key={c.carId}>
                    <td>{idx + 1}</td>
                    <td>{c.description}</td>
                    <td className="text-end fw-bold">{c.bookingsCount}</td>
                  </tr>
                ))}
              </tbody>
            </Table>
          )}
        </>
      )}
    </Container>
  );
}
