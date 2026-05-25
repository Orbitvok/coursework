import { Navbar as BSNavbar, Container, Nav, Button } from 'react-bootstrap';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';

export default function Navbar() {
  const { user, logout, hasRole } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/');
  };

  return (
    <BSNavbar bg="dark" variant="dark" expand="md" sticky="top">
      <Container>
        <BSNavbar.Brand as={Link} to="/" className="brand-logo">
          CarRent
        </BSNavbar.Brand>
        <BSNavbar.Toggle aria-controls="main-nav" />
        <BSNavbar.Collapse id="main-nav">
          <Nav className="me-auto">
            <Nav.Link as={NavLink} to="/" end>
              Каталог
            </Nav.Link>
            {user && hasRole('ADMIN') && (
              <Nav.Link as={NavLink} to="/my-bookings">
                Брони
              </Nav.Link>
            )}
            {user && !hasRole('ADMIN') && !hasRole('MANAGER') && (
              <Nav.Link as={NavLink} to="/my-bookings">
                Мои брони
              </Nav.Link>
            )}
            {user && hasRole('CLIENT') && (
              <Nav.Link as={NavLink} to="/account">
                Мой счёт
              </Nav.Link>
            )}
            {user && hasRole('MANAGER') && !hasRole('ADMIN') && (
              <Nav.Link as={NavLink} to="/manager">
                Статусы авто
              </Nav.Link>
            )}
            {user && hasRole('ADMIN') && (
              <Nav.Link as={NavLink} to="/admin/cars">
                Автопарк
              </Nav.Link>
            )}
            {user && hasRole('ADMIN') && (
              <Nav.Link as={NavLink} to="/analytics">
                Аналитика
              </Nav.Link>
            )}
          </Nav>
          <Nav>
            {user ? (
              <>
                <BSNavbar.Text className="me-3">
                  {user.firstName} {user.lastName}
                  <span className="badge bg-secondary ms-2">{user.roles?.join(', ')}</span>
                </BSNavbar.Text>
                <Button variant="outline-light" size="sm" onClick={handleLogout}>
                  Выйти
                </Button>
              </>
            ) : (
              <>
                <Nav.Link as={NavLink} to="/login">
                  Вход
                </Nav.Link>
                <Nav.Link as={NavLink} to="/register">
                  Регистрация
                </Nav.Link>
              </>
            )}
          </Nav>
        </BSNavbar.Collapse>
      </Container>
    </BSNavbar>
  );
}
