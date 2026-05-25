import { useEffect, useState } from 'react';
import { Container, Row, Col, Card, Form, Button, Alert, Table, Spinner, Badge } from 'react-bootstrap';
import apiClient, { extractError } from '../api/client.js';
import { TRANSACTION_TYPE_LABEL as TYPE_LABEL, TRANSACTION_TYPE_VARIANT as TYPE_VARIANT } from '../utils/labels.js';

export default function AccountPage() {
  const [account, setAccount] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [amount, setAmount] = useState('5000');
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [accRes, txRes] = await Promise.all([
        apiClient.get('/account/me'),
        apiClient.get('/account/transactions'),
      ]);
      setAccount(accRes.data);
      setTransactions(txRes.data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { load(); }, []);

  const deposit = async (e) => {
    e.preventDefault();
    setInfo(null);
    setError(null);
    setSubmitting(true);
    try {
      const { data } = await apiClient.post('/account/deposit', { amount: Number(amount) });
      setAccount(data);
      setInfo(`Счёт пополнен на ${Number(amount).toLocaleString('ru-RU')} ₽`);
      const txRes = await apiClient.get('/account/transactions');
      setTransactions(txRes.data);
    } catch (err) {
      setError(extractError(err));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <Container><Spinner /></Container>;

  return (
    <Container>
      <h2 className="mb-4">Мой счёт</h2>
      {info && <Alert variant="success" onClose={() => setInfo(null)} dismissible>{info}</Alert>}
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}

      <Row className="g-4 mb-4">
        <Col md={5}>
          <Card className="shadow-sm">
            <Card.Body>
              <Card.Subtitle className="text-muted mb-2">Текущий баланс</Card.Subtitle>
              <div className="display-5 text-primary">
                {Number(account?.balance ?? 0).toLocaleString('ru-RU')} ₽
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={7}>
          <Card className="shadow-sm">
            <Card.Body>
              <Card.Title>Пополнение счёта</Card.Title>
              <Form onSubmit={deposit} className="d-flex gap-2">
                <Form.Control
                  type="number"
                  min="1"
                  step="0.01"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  required
                />
                <Button type="submit" variant="primary" disabled={submitting}>
                  {submitting ? '...' : 'Пополнить'}
                </Button>
              </Form>
            </Card.Body>
          </Card>
        </Col>
      </Row>

      <h4>История операций</h4>
      {transactions.length === 0 ? (
        <div className="empty-state">Операций пока нет</div>
      ) : (
        <Table striped hover className="mt-3">
          <thead>
            <tr>
              <th>Дата</th>
              <th>Тип</th>
              <th>Сумма</th>
              <th>Баланс после</th>
              <th>Описание</th>
            </tr>
          </thead>
          <tbody>
            {transactions.map((t) => (
              <tr key={t.id}>
                <td>{t.createdAt}</td>
                <td><Badge bg={TYPE_VARIANT[t.type]}>{TYPE_LABEL[t.type]}</Badge></td>
                <td className={t.type === 'WITHDRAWAL' ? 'text-danger' : 'text-success'}>
                  {t.type === 'WITHDRAWAL' ? '−' : '+'}{Number(t.amount).toLocaleString('ru-RU')} ₽
                </td>
                <td>{Number(t.balanceAfter).toLocaleString('ru-RU')} ₽</td>
                <td>{t.description}</td>
              </tr>
            ))}
          </tbody>
        </Table>
      )}
    </Container>
  );
}
