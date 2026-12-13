import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../api/api";
import Loader from "../shared/Loader";
import ErrorPage from "../shared/ErrorPage";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import { Link } from "react-router-dom";

const statusBadge = {
  PENDING_PAYMENT: "bg-amber-100 text-amber-800",
  PLACED: "bg-blue-100 text-blue-800",
  COMPLETED: "bg-emerald-100 text-emerald-800",
  CANCELLED: "bg-rose-100 text-rose-800",
};

const ProfileOrders = () => {
  const [orders, setOrders] = useState([]);
  const [meta, setMeta] = useState({ page: 1, pageSize: 10, totalItems: 0, totalPages: 0 });
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [sortBy, setSortBy] = useState("createdAt");
  const [sortOrder, setSortOrder] = useState("desc");
  const [page, setPage] = useState(1);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);

  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        setLoading(true);
        const params = new URLSearchParams();
        params.set("page", String(page));
        params.set("pageSize", "10");
        params.set("sortBy", sortBy);
        params.set("sortOrder", sortOrder);
        if (statusFilter !== "ALL") {
          params.set("status", statusFilter);
        }
        const { data } = await api.get(`/v1/orders?${params.toString()}`);
        if (!mounted) return;
        setOrders(data?.data || []);
        setMeta(data?.meta || { page: 1, pageSize: 10, totalItems: 0, totalPages: 0 });
        setErrorMessage(null);
      } catch (e) {
        if (!mounted) return;
        setErrorMessage(extractErrorMessage(e, "Failed to load orders"));
      } finally {
        if (mounted) setLoading(false);
      }
    })();
    return () => {
      mounted = false;
    };
  }, [page, statusFilter, sortBy, sortOrder]);

  if (loading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">My Orders</h1>
          <p className="text-xs text-slate-500">Total visible orders: {meta.totalItems}</p>
        </div>

        <div className="flex flex-wrap gap-2">
          <select
            value={statusFilter}
            onChange={(e) => {
              setPage(1);
              setStatusFilter(e.target.value);
            }}
            className="border border-slate-300 rounded-lg px-3 py-1.5 text-sm"
          >
            <option value="ALL">All Statuses</option>
            <option value="PENDING_PAYMENT">Pending Payment</option>
            <option value="PLACED">Placed</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>

          <select
            value={`${sortBy}:${sortOrder}`}
            onChange={(e) => {
              const [sb, so] = e.target.value.split(":");
              setPage(1);
              setSortBy(sb);
              setSortOrder(so);
            }}
            className="border border-slate-300 rounded-lg px-3 py-1.5 text-sm"
          >
            <option value="createdAt:desc">Newest First</option>
            <option value="createdAt:asc">Oldest First</option>
            <option value="totalAmount:desc">Total: High to Low</option>
            <option value="totalAmount:asc">Total: Low to High</option>
          </select>
        </div>
      </div>

      {orders.length === 0 ? (
        <div className="text-slate-600 text-sm py-8 text-center">No orders match your filter.</div>
      ) : (
        <div className="space-y-3">
          {orders.map((o) => (
            <div
              key={o.orderId}
              className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 border border-slate-200 rounded-xl p-4 hover:border-[#0F766E] transition"
            >
              <div className="space-y-1">
                <div className="flex items-center gap-2.5">
                  <span className="font-mono font-bold text-slate-900">{o.orderId}</span>
                  <span className={`text-[11px] font-bold px-2.5 py-0.5 rounded-full ${statusBadge[o.status] || "bg-slate-100"}`}>
                    {o.status}
                  </span>
                </div>
                <div className="text-xs text-slate-600">
                  {o.items?.length || 0} item(s) · Payment: <strong>{o.payment?.method}</strong> ({o.payment?.status}) ·{" "}
                  {formatDateTime(o.createdAt)}
                </div>
              </div>

              <div className="flex items-center gap-4">
                <span className="text-base font-extrabold text-slate-900">
                  {formatPrice(o.totalAmount)}
                </span>
                <Link
                  to={`/profile/orders/${o.orderId}`}
                  className="bg-[#0F2942] hover:bg-[#1E3A5F] text-white text-xs font-semibold px-4 py-2 rounded-lg transition"
                >
                  View Details
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}

      {meta.totalPages > 1 && (
        <div className="flex items-center justify-center gap-3 pt-2">
          <button
            type="button"
            disabled={page <= 1}
            onClick={() => setPage((p) => p - 1)}
            className="px-3 py-1.5 border rounded text-xs font-semibold disabled:opacity-40"
          >
            Previous
          </button>
          <span className="text-xs text-slate-600">
            Page {meta.page} of {meta.totalPages}
          </span>
          <button
            type="button"
            disabled={page >= meta.totalPages}
            onClick={() => setPage((p) => p + 1)}
            className="px-3 py-1.5 border rounded text-xs font-semibold disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
};

export default ProfileOrders;
