import { Link } from 'react-router-dom';
import { Brand } from './Navbar';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container">
        <div className="footer-big">shop<em>sphere.</em></div>
        <div className="footer-grid">
          <div>
            <Brand light />
            <p>A small shop for goods worth keeping: tech, style and home, chosen with care and shipped fast.</p>
          </div>
          <div>
            <h5>Shop</h5>
            <ul>
              <li><Link to="/products?category=Electronics">Electronics</Link></li>
              <li><Link to="/products?category=Footwear">Footwear</Link></li>
              <li><Link to="/products?category=Accessories">Accessories</Link></li>
              <li><Link to="/products?category=Home%20%26%20Living">Home &amp; Living</Link></li>
            </ul>
          </div>
          <div>
            <h5>Account</h5>
            <ul>
              <li><Link to="/login">Sign in</Link></li>
              <li><Link to="/register">Create account</Link></li>
              <li><Link to="/orders">My orders</Link></li>
              <li><Link to="/cart">Cart</Link></li>
            </ul>
          </div>
          <div>
            <h5>For developers</h5>
            <ul>
              <li><a href="http://localhost:8080/swagger-ui.html" target="_blank" rel="noreferrer">API docs (Swagger UI) ↗</a></li>
              <li>REST API · port 8080</li>
              <li>Built as a REST Assured test target</li>
            </ul>
          </div>
        </div>
        <div className="footer-bottom">
          <span>© {new Date().getFullYear()} ShopSphere · Software Testing course project</span>
          <span>Product photography: Unsplash</span>
        </div>
      </div>
    </footer>
  );
}
