import { useEffect, useState } from 'react';
import { Container, Table, Badge, Button, Modal, Form, Alert, Spinner } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';
import { CAR_STATUS_LABEL, CAR_STATUS_VARIANT, CAR_STATUSES } from '../utils/labels.js';

export default function ManagerPage() {
  const [cars, setCars] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);
  const [showModal, setShowModal] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({
    newStatus: 'AVAILABLE',
    startDate: '',
    endDate: '',
    note: '',
  });
  const [submitting, setSubmitting] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const { data } = await apiClient.get('/cars');
      setCars(data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const openModal = (car) => {
    setEditing(car);
    setForm({
      newStatus: car.currentStatus,
      startDate: '',
      endDate: '',
      note: '',
    });
    setShowModal(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    setSubmitting(true);
    try {
      const payload = {
        newStatus: form.newStatus,
        startDate: form.startDate ? `${form.startDate}T00:00:00` : null,
        endDate: form.endDate ? `${form.endDate}T23:59:59` : null,
        note: form.note || null,
      };
      await apiClient.patch(`/cars/${editing.id}/status`, payload);
      setInfo(`Статус автомобиля #${editing.id} обновлён`);
      setShowModal(false);
      load();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Container>
      <h2 className="mb-4">Управление статусами автомобилей</h2>
      {info && <Alert variant="success" onClose={() => setInfo(null)} dismissible>{info}</Alert>}
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}

      {loading ? (
        <Spinner />
      ) : (
        <Table striped hover responsive>
          <thead>
            <tr>
              <th>#</th>
              <th>Автомобиль</th>
              <th>Гос. номер</th>
              <th>Цена/день</th>
              <th>Текущий статус</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {cars.map((c) => (
              <tr key={c.id}>
                <td>{c.id}</td>
                <td>{c.manufacturer} {c.model} ({c.color}, {c.manufactureYear})</td>
                <td>{c.licensePlate}</td>
                <td>{Number(c.pricePerDay).toLocaleString('ru-RU')} ₽</td>
                <td>
                  <Badge bg={CAR_STATUS_VARIANT[c.currentStatus]}>
                    {CAR_STATUS_LABEL[c.currentStatus] || c.currentStatus}
                  </Badge>
                </td>
                <td className="text-end">
                  <Button size="sm" variant="outline-primary" onClick={() => openModal(c)}>
                    Изменить статус
                  </Button>
                </td>
              </tr>
            ))}
          </tbody>
        </Table>
      )}

      <Modal show={showModal} onHide={() => setShowModal(false)}>
        <Modal.Header closeButton>
          <Modal.Title>Изменение статуса</Modal.Title>
        </Modal.Header>
        <Form onSubmit={handleSave}>
          <Modal.Body>
            {editing && (
              <p>
                Автомобиль: <strong>{editing.manufacturer} {editing.model}</strong> ({editing.licensePlate})
              </p>
            )}
            <Form.Group className="mb-3">
              <Form.Label>Новый статус *</Form.Label>
              <Form.Select
                value={form.newStatus}
                onChange={(e) => setForm({ ...form, newStatus: e.target.value })}
                required
              >
                {CAR_STATUSES.map((s) => (
                  <option key={s} value={s}>{CAR_STATUS_LABEL[s]}</option>
                ))}
              </Form.Select>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Начало интервала</Form.Label>
              <Form.Control
                type="date"
                value={form.startDate}
                onChange={(e) => setForm({ ...form, startDate: e.target.value })}
              />
              <Form.Text>Если пусто, используется текущее время</Form.Text>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Окончание интервала</Form.Label>
              <Form.Control
                type="date"
                value={form.endDate}
                onChange={(e) => setForm({ ...form, endDate: e.target.value })}
              />
              <Form.Text>Если пусто, интервал считается открытым</Form.Text>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Комментарий</Form.Label>
              <Form.Control
                as="textarea"
                rows={2}
                value={form.note}
                onChange={(e) => setForm({ ...form, note: e.target.value })}
              />
            </Form.Group>
          </Modal.Body>
          <Modal.Footer>
            <Button variant="secondary" onClick={() => setShowModal(false)}>Отмена</Button>
            <Button type="submit" variant="primary" disabled={submitting}>
              {submitting ? 'Сохранение…' : 'Сохранить'}
            </Button>
          </Modal.Footer>
        </Form>
      </Modal>
    </Container>
  );
}
