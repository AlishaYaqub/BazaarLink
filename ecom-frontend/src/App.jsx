import React from "react";
import "./App.css";
import { BrowserRouter as Router, Routes, Route } from "react-router-dom";
import { Toaster } from "react-hot-toast";
import Navbar from "./components/shared/Navbar";
import Footer from "./components/shared/Footer";
import Home from "./components/home/Home";
import Products from "./components/products/Products";
import ProductDetail from "./components/products/ProductDetail";
import About from "./components/About";
import Contact from "./components/Contact";
import Cart from "./components/cart/Cart";
import LogIn from "./components/auth/LogIn";
import Register from "./components/auth/Register";
import PrivateRoute from "./components/PrivateRoute";
import Checkout from "./components/checkout/Checkout";
import PaymentConfirmation from "./components/checkout/PaymentConfirmation";
import ProfileLayout from "./components/profile/ProfileLayout";
import ProfileHome from "./components/profile/ProfileHome";
import ProfileOrders from "./components/profile/ProfileOrders";
import ProfileOrderDetail from "./components/profile/ProfileOrderDetail";
import BuyerOffers from "./components/profile/BuyerOffers";
import AdminLayout from "./components/admin/AdminLayout";
import Dashboard from "./components/admin/dashboard/Dashboard";
import AdminProducts from "./components/admin/products/AdminProducts";
import Sellers from "./components/admin/sellers/Sellers";
import Orders from "./components/admin/orders/Orders";
import Category from "./components/admin/categories/Category";
import AdminUsers from "./components/admin/users/AdminUsers";
import AdminPayments from "./components/admin/payments/AdminPayments";
import AdminAuditLogs from "./components/admin/audit/AdminAuditLogs";
import SellerLayout from "./components/seller/SellerLayout";
import SellerDashboard from "./components/seller/dashboard/SellerDashboard";
import SellerOffers from "./components/seller/SellerOffers";
import SellerProfile from "./components/seller/SellerProfile";

function App() {
  return (
    <React.Fragment>
      <Router>
        <Navbar />
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/products" element={<Products />} />
          <Route path="/products/:productId" element={<ProductDetail />} />
          <Route path="/about" element={<About />} />
          <Route path="/contact" element={<Contact />} />
          <Route path="/cart" element={<Cart />} />

          <Route path="/" element={<PrivateRoute customerOnly />}>
            <Route path="/checkout" element={<Checkout />} />
            <Route path="/order-confirm" element={<PaymentConfirmation />} />
            <Route path="/profile" element={<ProfileLayout />}>
              <Route index element={<ProfileHome />} />
              <Route path="orders" element={<ProfileOrders />} />
              <Route path="orders/:orderId" element={<ProfileOrderDetail />} />
              <Route path="offers" element={<BuyerOffers />} />
            </Route>
          </Route>

          <Route path="/" element={<PrivateRoute publicPage />}>
            <Route path="/login" element={<LogIn />} />
            <Route path="/register" element={<Register />} />
          </Route>

          <Route path="/" element={<PrivateRoute adminOnly />}>
            <Route path="/admin" element={<AdminLayout />}>
              <Route index element={<Dashboard />} />
              <Route path="products" element={<AdminProducts />} />
              <Route path="sellers" element={<Sellers />} />
              <Route path="orders" element={<Orders />} />
              <Route path="categories" element={<Category />} />
              <Route path="users" element={<AdminUsers />} />
              <Route path="payments" element={<AdminPayments />} />
              <Route path="audit-logs" element={<AdminAuditLogs />} />
            </Route>
          </Route>

          <Route path="/" element={<PrivateRoute sellerOnly />}>
            <Route path="/seller" element={<SellerLayout />}>
              <Route index element={<SellerDashboard />} />
              <Route path="products" element={<AdminProducts />} />
              <Route path="orders" element={<Orders />} />
              <Route path="offers" element={<SellerOffers />} />
              <Route path="profile" element={<SellerProfile />} />
            </Route>
          </Route>
        </Routes>
        <Footer />
      </Router>
      <Toaster position="bottom-center" />
    </React.Fragment>
  );
}

export default App;
