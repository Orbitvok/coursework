import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext.jsx';

export default function ProtectedRoute({ children, role, roles }) {
  const { user, hasRole } = useAuth();
  const location = useLocation();

  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  const requiredRoles = roles ?? (role ? [role] : []);
  if (requiredRoles.length > 0 && !requiredRoles.some((r) => hasRole(r))) {
    return <Navigate to="/" replace />;
  }
  return children;
}
