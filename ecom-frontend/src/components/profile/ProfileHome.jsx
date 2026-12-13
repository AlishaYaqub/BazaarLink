import React, { useEffect, useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import api, { extractErrorMessage } from "../../api/api";
import Loader from "../shared/Loader";
import AddressInfo from "../checkout/AddressInfo";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import { Link } from "react-router-dom";
import toast from "react-hot-toast";

const ProfileHome = () => {
  const dispatch = useDispatch();
  const { user, address } = useSelector((state) => state.auth);
  const [orders, setOrders] = useState([]);
  const [loadingOrders, setLoadingOrders] = useState(false);

  const [fullName, setFullName] = useState(user?.fullName || "");
  const [phone, setPhone] = useState(user?.phone || "");
  const [savingProfile, setSavingProfile] = useState(false);

  useEffect(() => {
    setFullName(user?.fullName || "");
    setPhone(user?.phone || "");
  }, [user]);

  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        setLoadingOrders(true);
        const { data } = await api.get("/v1/orders?page=1&pageSize=5&sortBy=createdAt&sortOrder=desc");
        if (!mounted) return;
        setOrders(data?.data || []);
      } catch {
        // silent
      } finally {
        if (mounted) setLoadingOrders(false);
      }
    })();
    return () => {
      mounted = false;
    };
  }, []);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    try {
      setSavingProfile(true);
      const { data } = await api.put("/auth/profile", { fullName, phone });
      const updatedUser = { ...user, fullName: data.fullName, phone: data.phone };
      dispatch({ type: "UPDATE_USER_PROFILE", payload: updatedUser });
      localStorage.setItem("auth", JSON.stringify(updatedUser));
      toast.success("Profile updated");
    } catch (err) {
      toast.error(extractErrorMessage(err, "Could not update profile"));
    } finally {
      setSavingProfile(false);
    }
  };

  return (
    <div className="space-y-8">
      <div className="grid lg:grid-cols-2 gap-6">
        {/* Account Details */}
        <form
          onSubmit={handleSaveProfile}
          className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs space-y-4"
        >
          <div className="flex items-center justify-between">
            <h2 className="text-xl font-bold text-slate-900">Buyer Account</h2>
            <span className="text-xs font-mono px-2 py-0.5 rounded bg-slate-100 text-slate-600">
              {user?.publicId || user?.username}
            </span>
          </div>
          <div className="text-xs text-slate-500">
            Username: <strong>{user?.username}</strong> · Email: <strong>{user?.email}</strong>
          </div>

          <div className="space-y-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
              <input
                type="text"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Phone</label>
              <input
                type="text"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="+923001234567"
                className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
              />
            </div>
            <button
              type="submit"
              disabled={savingProfile}
              className="bg-[#0F766E] hover:bg-[#0D9488] text-white text-sm font-semibold px-5 py-2 rounded-lg transition cursor-pointer"
            >
              {savingProfile ? "Saving..." : "Update Profile"}
            </button>
          </div>
        </form>

        {/* Recent Orders */}
        <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-xl font-bold text-slate-900">Recent Orders</h2>
            <Link to="/profile/orders" className="text-xs font-semibold text-[#0F766E] hover:underline">
              View All
            </Link>
          </div>
          {loadingOrders ? (
            <Loader />
          ) : orders.length === 0 ? (
            <div className="text-slate-500 text-sm">You have not placed any orders yet.</div>
          ) : (
            <div className="space-y-2.5">
              {orders.map((o) => (
                <Link
                  key={o.orderId}
                  to={`/profile/orders/${o.orderId}`}
                  className="flex items-center justify-between border border-slate-200 hover:border-[#0F766E] rounded-lg p-3 transition"
                >
                  <div>
                    <div className="font-mono text-sm font-bold text-slate-900">{o.orderId}</div>
                    <div className="text-xs text-slate-500">
                      {o.status} · {o.payment?.method} ({o.payment?.status}) · {formatDateTime(o.createdAt)}
                    </div>
                  </div>
                  <div className="text-sm font-bold text-slate-900">{formatPrice(o.totalAmount)}</div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Saved Delivery Addresses */}
      <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
        <AddressInfo address={address} />
      </div>
    </div>
  );
};

export default ProfileHome;
