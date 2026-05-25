import { useState } from 'react';
import { Container, Card, Form, Button, Alert } from 'react-bootstrap';
import { useNavigate, Link, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';
import { extractError } from '../api/client.js';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await login(form.email, form.password);
      const dest = location.state?.from?.pathname || '/';
      navigate(dest, { replace: true });
    } catch (err) {
      setError(extractError(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Container style={{ maxWidth: 460 }}>
      <Card className="shadow-sm">
        <Card.Body>
          <Card.Title as="h3" className="mb-3">Вход в систему</Card.Title>
          {error && <Alert variant="danger">{error}</Alert>}
          <Form onSubmit={handleSubmit}>
            <Form.Group className="mb-3" controlId="email">
              <Form.Label>Email</Form.Label>
              <Form.Control
                type="email"
                name="email"
                value={form.email}
                onChange={handleChange}
                required
                autoFocus
              />
            </Form.Group>
            <Form.Group className="mb-3" controlId="password">
              <Form.Label>Пароль</Form.Label>
              <Form.Control
                type="password"
                name="password"
                value={form.password}
                onChange={handleChange}
                required
              />
            </Form.Group>
            <Button type="submit" variant="primary" className="w-100" disabled={loading}>
              {loading ? 'Вход…' : 'Войти'}
            </Button>
          </Form>
          <div className="mt-3 text-center">
            Нет аккаунта? <Link to="/register">Зарегистрируйтесь</Link>
          </div>
          <hr />
          <div className="text-muted small">
            <strong>Тестовые учётные записи:</strong>
            <ul className="mb-0">
              <li>admin@test.com / admin123</li>
              <li>manager@test.com / manager123</li>
              <li>client@test.com / client123 (баланс 100&nbsp;000 ₽)</li>
            </ul>
          </div>
        </Card.Body>
      </Card>
    </Container>
  );
}
