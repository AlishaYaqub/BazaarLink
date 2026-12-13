import { Badge } from "@mui/material";
import { useEffect, useState } from "react";
import { FaBell, FaShoppingCart, FaSignInAlt, FaStore } from "react-icons/fa";
import { IoIosMenu } from "react-icons/io";
import { RxCross2 } from "react-icons/rx";
import { useSelector } from "react-redux";
import { Link, useLocation } from "react-router-dom";
import UserMenu from "../UserMenu";
import { getEffectiveRole } from "../../utils/role";
import api from "../../api/api";

const Navbar = () => {
  const path = useLocation().pathname;
  const [navbarOpen, setNavbarOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  const { cart } = useSelector((state) => state.carts);
  const { user } = useSelector((state) => state.auth);

  const effectiveRole = getEffectiveRole(user);
  const isAdmin = effectiveRole === "ADMIN";
  const isSeller = effectiveRole === "SELLER";
  const isCustomer = effectiveRole === "USER";

  const cartItemCount = (cart || []).reduce((acc, item) => acc + Number(item?.quantity || 0), 0);

  useEffect(() => {
    if (!user?.id) {
      return undefined;
    }
    let active = true;
    const loadNotifs = async () => {
      try {
        const { data } = await api.get("/v1/notifications");
        if (!active) return;
        setNotifications(data?.data || []);
        setUnreadCount(data?.meta?.unreadCount || 0);
      } catch {
        // silent fail on nav poll
      }
    };
    loadNotifs();
    const timer = setInterval(loadNotifs, 20000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [user?.id, path]);

  const markAllRead = async () => {
    try {
      await api.post("/v1/notifications/read-all");
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // ignore
    }
  };

  return (
    <header className="h-[70px] bg-[#0F2942] text-white z-40 flex items-center sticky top-0 border-b border-slate-700/60 shadow-sm">
      <div className="max-w-7xl mx-auto lg:px-8 sm:px-6 px-4 w-full flex justify-between items-center">
        {/* Left: BazaarLink Logo */}
        <Link
          to="/"
          className="flex items-center gap-2.5 text-xl font-bold tracking-tight hover:opacity-95 transition"
        >
          <span className="flex items-center justify-center w-9 h-9 rounded-lg bg-[#0F766E] text-white shadow-xs">
            <FaStore className="text-lg" />
          </span>
          <div className="flex flex-col leading-none">
            <span className="text-white font-bold text-lg">BazaarLink</span>
            <span className="text-[10px] font-medium tracking-widest uppercase text-teal-300">
              Pakistan C2C
            </span>
          </div>
        </Link>

        {/* Center/Right Navigation */}
        <ul
          className={`flex sm:gap-7 gap-4 sm:items-center text-sm sm:static absolute left-0 top-[70px] ${
            navbarOpen ? "h-fit py-5 border-b border-slate-700" : "h-0 overflow-hidden"
          } transition-all duration-200 sm:h-fit sm:bg-transparent bg-[#0F2942] sm:w-fit w-full sm:flex-row flex-col px-6 sm:px-0 z-40`}
        >
          {[
            { name: "Home", path: "/" },
            { name: "Products", path: "/products" },
            { name: "About", path: "/about" },
            { name: "Contact", path: "/contact" },
          ].map((item) => (
            <li key={item.name}>
              <Link
                to={item.path}
                onClick={() => setNavbarOpen(false)}
                className={`transition-colors py-1 ${
                  path === item.path
                    ? "text-white font-semibold border-b-2 border-teal-400"
                    : "text-slate-300 hover:text-white"
                }`}
              >
                {item.name}
              </Link>
            </li>
          ))}

          {isCustomer && (
            <>
              <li>
                <Link
                  to="/profile/orders"
                  onClick={() => setNavbarOpen(false)}
                  className={`${
                    path.startsWith("/profile/orders")
                      ? "text-white font-semibold border-b-2 border-teal-400"
                      : "text-slate-300 hover:text-white"
                  }`}
                >
                  My Orders
                </Link>
              </li>
              <li>
                <Link
                  to="/profile/offers"
                  onClick={() => setNavbarOpen(false)}
                  className={`${
                    path.startsWith("/profile/offers")
                      ? "text-white font-semibold border-b-2 border-teal-400"
                      : "text-slate-300 hover:text-white"
                  }`}
                >
                  My Offers
                </Link>
              </li>
            </>
          )}

          {isAdmin && (
            <li>
              <Link
                to="/admin"
                onClick={() => setNavbarOpen(false)}
                className="px-3 py-1.5 rounded-md bg-teal-700/40 border border-teal-500/40 text-teal-100 hover:bg-teal-700 transition font-medium"
              >
                Admin Panel
              </Link>
            </li>
          )}

          {isSeller && (
            <li>
              <Link
                to="/seller"
                onClick={() => setNavbarOpen(false)}
                className="px-3 py-1.5 rounded-md bg-teal-700/40 border border-teal-500/40 text-teal-100 hover:bg-teal-700 transition font-medium"
              >
                Seller Hub
              </Link>
            </li>
          )}

          {!isAdmin && !isSeller && (
            <li>
              <Link
                to="/cart"
                onClick={() => setNavbarOpen(false)}
                className="flex items-center text-slate-200 hover:text-white transition"
                aria-label="Shopping Cart"
              >
                <Badge
                  showZero
                  badgeContent={cartItemCount}
                  color="success"
                  overlap="circular"
                >
                  <FaShoppingCart size={20} />
                </Badge>
              </Link>
            </li>
          )}

          {user && user.id && (
            <li className="relative">
              <button
                type="button"
                onClick={() => setNotifOpen((prev) => !prev)}
                className="flex items-center text-slate-200 hover:text-white transition"
                aria-label="Notifications"
              >
                <Badge badgeContent={unreadCount} color="warning" overlap="circular">
                  <FaBell size={18} />
                </Badge>
              </button>
              {notifOpen && (
                <div className="absolute right-0 mt-3 w-80 bg-white text-slate-800 rounded-lg shadow-xl border border-slate-200 overflow-hidden z-50">
                  <div className="flex items-center justify-between px-4 py-2.5 bg-slate-50 border-b border-slate-200">
                    <span className="text-xs font-bold uppercase tracking-wide text-slate-700">
                      Notifications
                    </span>
                    {unreadCount > 0 && (
                      <button
                        type="button"
                        onClick={markAllRead}
                        className="text-xs text-[#0F766E] font-semibold hover:underline"
                      >
                        Mark all read
                      </button>
                    )}
                  </div>
                  <div className="max-h-72 overflow-y-auto divide-y divide-slate-100">
                    {notifications.length === 0 ? (
                      <p className="p-4 text-xs text-slate-500 text-center">
                        No notifications yet.
                      </p>
                    ) : (
                      notifications.slice(0, 8).map((n) => (
                        <div
                          key={n.id}
                          className={`p-3 text-xs ${n.read ? "bg-white" : "bg-teal-50/50"}`}
                        >
                          <div className="font-semibold text-slate-800">{n.title}</div>
                          <div className="text-slate-600 mt-0.5">{n.message}</div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              )}
            </li>
          )}

          {user && user.id ? (
            <li>
              <UserMenu />
            </li>
          ) : (
            <li>
              <Link
                to="/login"
                onClick={() => setNavbarOpen(false)}
                className="flex items-center gap-2 px-4 py-2 bg-[#0F766E] hover:bg-[#0D9488] text-white rounded-md font-medium transition shadow-xs"
              >
                <FaSignInAlt />
                Login
              </Link>
            </li>
          )}
        </ul>

        <button
          onClick={() => setNavbarOpen(!navbarOpen)}
          className="sm:hidden p-1 text-white"
          aria-label="Toggle navigation"
        >
          {navbarOpen ? <RxCross2 className="text-2xl" /> : <IoIosMenu className="text-2xl" />}
        </button>
      </div>
    </header>
  );
};

export default Navbar;
