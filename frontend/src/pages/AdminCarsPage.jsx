import { useEffect, useState } from 'react';
import { Container, Table, Badge, Button, Modal, Form, Alert, Spinner, Row, Col, ListGroup, Image } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';
import {
  CAR_STATUS_LABEL,
  CAR_STATUS_VARIANT,
  CAR_STATUSES,
  BOOKING_STATUS_LABEL,
  BOOKING_STATUS_VARIANT,
} from '../utils/labels.js';

const EMPTY_CREATE = {
  modelId: '',
  licensePlate: '',
  color: '',
  manufactureYear: new Date().getFullYear(),
  pricePerDay: '',
  mileageKm: 0,
};

const EMPTY_EDIT = {
  pricePerDay: '',
  color: '',
  mileageKm: '',
};

const EMPTY_STATUS = {
  newStatus: 'AVAILABLE',
  startDate: '',
  endDate: '',
  note: '',
};

export default function AdminCarsPage() {
  const [cars, setCars] = useState([]);
  const [models, setModels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [showCreate, setShowCreate] = useState(false);
  const [createForm, setCreateForm] = useState(EMPTY_CREATE);
  const [createPhoto, setCreatePhoto] = useState(null);

  const [showEdit, setShowEdit] = useState(false);
  const [editing, setEditing] = useState(null);
  const [editForm, setEditForm] = useState(EMPTY_EDIT);
  const [editPhoto, setEditPhoto] = useState(null);

  const [showState, setShowState] = useState(false);
  const [stateData, setStateData] = useState(null);
  const [stateLoading, setStateLoading] = useState(false);

  const [showStatus, setShowStatus] = useState(false);
  const [statusForm, setStatusForm] = useState(EMPTY_STATUS);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const { data } = await apiClient.get('/cars');
      setCars(data);
    } catch (err) {
      setError(extractError(err));
    }
    try {
      const { data } = await apiClient.get('/admin/cars/models');
      setModels(data);
    } catch (err) {
      console.warn('Не удалось загрузить список моделей', err);
    }
    setLoading(false);
  };

  useEffect(() => { load(); }, []);

  const uploadPhoto = async (carId, file) => {
    const form = new FormData();
    form.append('file', file);
    await apiClient.post(`/admin/cars/${carId}/photo`, form, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  };

  const openCreate = () => {
    setCreateForm(EMPTY_CREATE);
    setCreatePhoto(null);
    setShowCreate(true);
  };

  const handleCreate = async (e) => {
    e.preventDefault();
    setError(null); setInfo(null);
    setSubmitting(true);
    try {
      const payload = {
        modelId: Number(createForm.modelId),
        licensePlate: createForm.licensePlate.trim(),
        color: createForm.color.trim(),
        manufactureYear: Number(createForm.manufactureYear),
        pricePerDay: Number(createForm.pricePerDay),
        mileageKm: createForm.mileageKm ? Number(createForm.mileageKm) : 0,
      };
      const { data: created } = await apiClient.post('/admin/cars', payload);
      if (createPhoto) {
        await uploadPhoto(created.id, createPhoto);
      }
      setInfo('Автомобиль добавлен в парк');
      setShowCreate(false);
      load();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const openEdit = (car) => {
    setEditing(car);
    setEditForm({
      pricePerDay: car.pricePerDay,
      color: car.color,
      mileageKm: car.mileageKm ?? '',
    });
    setEditPhoto(null);
    setShowEdit(true);
  };

  const handleEdit = async (e) => {
    e.preventDefault();
    setError(null); setInfo(null);
    setSubmitting(true);
    try {
      const payload = {
        pricePerDay: editForm.pricePerDay ? Number(editForm.pricePerDay) : null,
        color: editForm.color || null,
        mileageKm: editForm.mileageKm === '' ? null : Number(editForm.mileageKm),
      };
      await apiClient.put(`/admin/cars/${editing.id}`, payload);
      if (editPhoto) {
        await uploadPhoto(editing.id, editPhoto);
      }
      setInfo(`Автомобиль #${editing.id} обновлён`);
      setShowEdit(false);
      load();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (car) => {
    if (!window.confirm(`Удалить ${car.manufacturer} ${car.model} (${car.licensePlate})?`)) return;
    setError(null); setInfo(null);
    try {
      await apiClient.delete(`/admin/cars/${car.id}`);
      setInfo(`Автомобиль #${car.id} удалён`);
      load();
    } catch (err) {
      setError(extractError(err));
    }
  };

  const openState = async (car) => {
    setShowState(true);
    setStateLoading(true);
    setStateData(null);
    try {
      const { data } = await apiClient.get(`/admin/cars/${car.id}/state`);
      setStateData(data);
    } catch (err) {
      setError(extractError(err));
      setShowState(false);
    } finally {
      setStateLoading(false);
    }
  };

  const openStatus = (car) => {
    setEditing(car);
    setStatusForm({
      newStatus: car.currentStatus,
      startDate: '',
      endDate: '',
      note: '',
    });
    setShowStatus(true);
  };

  const handleStatus = async (e) => {
    e.preventDefault();
    setError(null); setInfo(null);
    setSubmitting(true);
    try {
      const payload = {
        newStatus: statusForm.newStatus,
        startDate: statusForm.startDate ? `${statusForm.startDate}T00:00:00` : null,
        endDate: statusForm.endDate ? `${statusForm.endDate}T23:59:59` : null,
        note: statusForm.note || null,
      };
      await apiClient.patch(`/cars/${editing.id}/status`, payload);
      setInfo(`Статус автомобиля #${editing.id} обновлён`);
      setShowStatus(false);
      load();
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Container>
      <div className="d-flex justify-content-between align-items-center mb-4">
        <h2 className="mb-0">Управление автопарком</h2>
        <Button variant="primary" onClick={openCreate}>+ Добавить автомобиль</Button>
      </div>

      {info && <Alert variant="success" onClose={() => setInfo(null)} dismissible>{info}</Alert>}
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}

      {loading ? (
        <Spinner />
      ) : (
        <Table striped hover responsive>
          <thead>
            <tr>
              <th>#</th>
              <th>Фото</th>
              <th>Автомобиль</th>
              <th>Гос. номер</th>
              <th>Год</th>
              <th>Пробег</th>
              <th>Цена/день</th>
              <th>Статус</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {cars.map((c) => (
              <tr key={c.id}>
                <td>{c.id}</td>
                <td>
                  {c.photo
                    ? <Image src={c.photo} thumbnail style={{ width: 80, height: 50, objectFit: 'cover' }} />
                    : <span className="text-muted small">нет фото</span>}
                </td>
                <td>{c.manufacturer} {c.model} ({c.color})</td>
                <td>{c.licensePlate}</td>
                <td>{c.manufactureYear}</td>
                <td>{c.mileageKm ?? '—'} км</td>
                <td>{Number(c.pricePerDay).toLocaleString('ru-RU')} ₽</td>
                <td>
                  <Badge bg={CAR_STATUS_VARIANT[c.currentStatus]}>
                    {CAR_STATUS_LABEL[c.currentStatus] || c.currentStatus}
                  </Badge>
                </td>
                <td className="text-end text-nowrap">
                  <Button size="sm" variant="outline-info" onClick={() => openState(c)}>Состояние</Button>{' '}
                  <Button size="sm" variant="outline-warning" onClick={() => openStatus(c)}>Статус</Button>{' '}
                  <Button size="sm" variant="outline-primary" onClick={() => openEdit(c)}>Изменить</Button>{' '}
                  <Button size="sm" variant="outline-danger" onClick={() => handleDelete(c)}>Удалить</Button>
                </td>
              </tr>
            ))}
          </tbody>
        </Table>
      )}

      <Modal show={showCreate} onHide={() => setShowCreate(false)} size="lg">
        <Modal.Header closeButton><Modal.Title>Новый автомобиль</Modal.Title></Modal.Header>
        <Form onSubmit={handleCreate}>
          <Modal.Body>
            <Row>
              <Col md={12}>
                <Form.Group className="mb-3">
                  <Form.Label>Модель *</Form.Label>
                  <Form.Select
                    value={createForm.modelId}
                    onChange={(e) => setCreateForm({ ...createForm, modelId: e.target.value })}
                    required
                  >
                    <option value="">— выберите —</option>
                    {models.map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.manufacturer} {m.name} ({m.bodyType}, {m.seats} мест)
                      </option>
                    ))}
                  </Form.Select>
                </Form.Group>
              </Col>
              <Col md={6}>
                <Form.Group className="mb-3">
                  <Form.Label>Гос. номер *</Form.Label>
                  <Form.Control
                    value={createForm.licensePlate}
                    onChange={(e) => setCreateForm({ ...createForm, licensePlate: e.target.value })}
                    required maxLength={20}
                  />
                </Form.Group>
              </Col>
              <Col md={6}>
                <Form.Group className="mb-3">
                  <Form.Label>Цвет *</Form.Label>
                  <Form.Control
                    value={createForm.color}
                    onChange={(e) => setCreateForm({ ...createForm, color: e.target.value })}
                    required maxLength={30}
                  />
                </Form.Group>
              </Col>
              <Col md={4}>
                <Form.Group className="mb-3">
                  <Form.Label>Год выпуска *</Form.Label>
                  <Form.Control
                    type="number" min="1980" max="2100"
                    value={createForm.manufactureYear}
                    onChange={(e) => setCreateForm({ ...createForm, manufactureYear: e.target.value })}
                    required
                  />
                </Form.Group>
              </Col>
              <Col md={4}>
                <Form.Group className="mb-3">
                  <Form.Label>Цена ₽/день *</Form.Label>
                  <Form.Control
                    type="number" min="0.01" step="0.01"
                    value={createForm.pricePerDay}
                    onChange={(e) => setCreateForm({ ...createForm, pricePerDay: e.target.value })}
                    required
                  />
                </Form.Group>
              </Col>
              <Col md={4}>
                <Form.Group className="mb-3">
                  <Form.Label>Пробег, км</Form.Label>
                  <Form.Control
                    type="number" min="0"
                    value={createForm.mileageKm}
                    onChange={(e) => setCreateForm({ ...createForm, mileageKm: e.target.value })}
                  />
                </Form.Group>
              </Col>
              <Col md={12}>
                <Form.Group className="mb-3">
                  <Form.Label>Фото автомобиля</Form.Label>
                  <Form.Control
                    type="file"
                    accept="image/jpeg,image/png,image/webp,image/gif"
                    onChange={(e) => setCreatePhoto(e.target.files?.[0] || null)}
                  />
                  <Form.Text>До 5 МБ, форматы: JPG/PNG/WEBP/GIF. Файл сохранится локально на сервере.</Form.Text>
                </Form.Group>
              </Col>
            </Row>
          </Modal.Body>
          <Modal.Footer>
            <Button variant="secondary" onClick={() => setShowCreate(false)}>Отмена</Button>
            <Button type="submit" variant="primary" disabled={submitting}>
              {submitting ? 'Сохранение…' : 'Добавить'}
            </Button>
          </Modal.Footer>
        </Form>
      </Modal>

      <Modal show={showEdit} onHide={() => setShowEdit(false)}>
        <Modal.Header closeButton><Modal.Title>Редактирование автомобиля</Modal.Title></Modal.Header>
        <Form onSubmit={handleEdit}>
          <Modal.Body>
            {editing && (
              <p className="text-muted">
                <strong>{editing.manufacturer} {editing.model}</strong> ({editing.licensePlate})
              </p>
            )}
            <Form.Group className="mb-3">
              <Form.Label>Цена ₽/день</Form.Label>
              <Form.Control
                type="number" min="0.01" step="0.01"
                value={editForm.pricePerDay}
                onChange={(e) => setEditForm({ ...editForm, pricePerDay: e.target.value })}
              />
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Цвет</Form.Label>
              <Form.Control
                value={editForm.color}
                onChange={(e) => setEditForm({ ...editForm, color: e.target.value })}
                maxLength={30}
              />
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Пробег, км</Form.Label>
              <Form.Control
                type="number" min="0"
                value={editForm.mileageKm}
                onChange={(e) => setEditForm({ ...editForm, mileageKm: e.target.value })}
              />
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Новое фото</Form.Label>
              <Form.Control
                type="file"
                accept="image/jpeg,image/png,image/webp,image/gif"
                onChange={(e) => setEditPhoto(e.target.files?.[0] || null)}
              />
              <Form.Text>Оставьте пустым, чтобы не менять текущее фото.</Form.Text>
            </Form.Group>
          </Modal.Body>
          <Modal.Footer>
            <Button variant="secondary" onClick={() => setShowEdit(false)}>Отмена</Button>
            <Button type="submit" variant="primary" disabled={submitting}>
              {submitting ? 'Сохранение…' : 'Сохранить'}
            </Button>
          </Modal.Footer>
        </Form>
      </Modal>

      <Modal show={showStatus} onHide={() => setShowStatus(false)}>
        <Modal.Header closeButton><Modal.Title>Изменение статуса</Modal.Title></Modal.Header>
        <Form onSubmit={handleStatus}>
          <Modal.Body>
            {editing && (
              <p className="text-muted">
                <strong>{editing.manufacturer} {editing.model}</strong> ({editing.licensePlate})
              </p>
            )}
            <Form.Group className="mb-3">
              <Form.Label>Новый статус *</Form.Label>
              <Form.Select
                value={statusForm.newStatus}
                onChange={(e) => setStatusForm({ ...statusForm, newStatus: e.target.value })}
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
                value={statusForm.startDate}
                onChange={(e) => setStatusForm({ ...statusForm, startDate: e.target.value })}
              />
              <Form.Text>Если пусто, используется текущее время</Form.Text>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Окончание интервала</Form.Label>
              <Form.Control
                type="date"
                value={statusForm.endDate}
                onChange={(e) => setStatusForm({ ...statusForm, endDate: e.target.value })}
              />
              <Form.Text>Если пусто, интервал считается открытым</Form.Text>
            </Form.Group>
            <Form.Group className="mb-3">
              <Form.Label>Комментарий</Form.Label>
              <Form.Control
                as="textarea" rows={2}
                value={statusForm.note}
                onChange={(e) => setStatusForm({ ...statusForm, note: e.target.value })}
              />
            </Form.Group>
          </Modal.Body>
          <Modal.Footer>
            <Button variant="secondary" onClick={() => setShowStatus(false)}>Отмена</Button>
            <Button type="submit" variant="primary" disabled={submitting}>
              {submitting ? 'Сохранение…' : 'Сохранить'}
            </Button>
          </Modal.Footer>
        </Form>
      </Modal>

      <Modal show={showState} onHide={() => setShowState(false)} size="lg">
        <Modal.Header closeButton><Modal.Title>Текущее состояние автомобиля</Modal.Title></Modal.Header>
        <Modal.Body>
          {stateLoading ? <Spinner /> : stateData ? (
            <>
              <h5>{stateData.description}</h5>
              <p className="text-muted mb-3">Гос. номер: {stateData.licensePlate}</p>
              <ListGroup className="mb-3">
                <ListGroup.Item className="d-flex justify-content-between">
                  <span>Текущий статус:</span>
                  <Badge bg={CAR_STATUS_VARIANT[stateData.currentStatus]}>
                    {CAR_STATUS_LABEL[stateData.currentStatus] || stateData.currentStatus}
                  </Badge>
                </ListGroup.Item>
                <ListGroup.Item className="d-flex justify-content-between">
                  <span>Цена в день:</span>
                  <strong>{Number(stateData.pricePerDay).toLocaleString('ru-RU')} ₽</strong>
                </ListGroup.Item>
                <ListGroup.Item className="d-flex justify-content-between">
                  <span>Пробег:</span>
                  <span>{stateData.mileageKm ?? '—'} км</span>
                </ListGroup.Item>
              </ListGroup>
              {stateData.activeBooking && (
                <>
                  <h6>Активная аренда</h6>
                  <ListGroup className="mb-3">
                    <ListGroup.Item>
                      <strong>{stateData.activeBooking.clientName}</strong>{' • '}
                      <Badge bg={BOOKING_STATUS_VARIANT[stateData.activeBooking.status]}>
                        {BOOKING_STATUS_LABEL[stateData.activeBooking.status]}
                      </Badge>
                    </ListGroup.Item>
                    <ListGroup.Item className="d-flex justify-content-between">
                      <span>Период:</span>
                      <span>{stateData.activeBooking.startDate} → {stateData.activeBooking.endDate}</span>
                    </ListGroup.Item>
                    <ListGroup.Item className="d-flex justify-content-between">
                      <span>Сумма:</span>
                      <strong>{Number(stateData.activeBooking.totalAmount).toLocaleString('ru-RU')} ₽</strong>
                    </ListGroup.Item>
                  </ListGroup>
                </>
              )}
              <h6>История статусов (последние 10)</h6>
              {stateData.recentIntervals?.length === 0 ? (
                <p className="text-muted">История пуста</p>
              ) : (
                <Table size="sm" striped>
                  <thead>
                    <tr><th>Статус</th><th>С</th><th>По</th><th>Кто</th><th>Комментарий</th></tr>
                  </thead>
                  <tbody>
                    {stateData.recentIntervals.map((i) => (
                      <tr key={i.id}>
                        <td><Badge bg={CAR_STATUS_VARIANT[i.status]}>{CAR_STATUS_LABEL[i.status]}</Badge></td>
                        <td>{i.startDate}</td>
                        <td>{i.endDate || <em className="text-muted">открыт</em>}</td>
                        <td>{i.createdBy || '—'}</td>
                        <td>{i.note || '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </Table>
              )}
            </>
          ) : null}
        </Modal.Body>
      </Modal>
    </Container>
  );
}
