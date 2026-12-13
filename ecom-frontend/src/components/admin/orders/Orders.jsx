import React from "react";
import { FaShoppingCart } from "react-icons/fa";
import { useSelector } from "react-redux";
import { useNavigate, useSearchParams } from "react-router-dom";
import OrderTable from "./OrderTable";
import useOrderFilter from "../../../hooks/useOrderFilter";
import { getEffectiveRole } from "../../../utils/role";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";

const Orders = () => {
  const { adminOrder, pagination } = useSelector((state) => state.order);
  const { user } = useSelector((state) => state.auth);
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const isAdmin = getEffectiveRole(user) === "ADMIN";
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  useOrderFilter();

  const currentStatus = searchParams.get("status") || "ALL";
  const currentSort = searchParams.get("sortOrder") || "desc";

  const updateFilter = (key, value) => {
    const next = new URLSearchParams(searchParams);
    next.set("page", "1");
    if (!value || value === "ALL") {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    navigate(`?${next.toString()}`);
  };

  if (errorMessage) {
    return <ErrorPage message={errorMessage} />;
  }

  const emptyOrder = !adminOrder || adminOrder.length === 0;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            {isAdmin ? "Platform Orders" : "Own-Store Orders"}
          </h1>
          <p className="text-xs text-slate-500 mt-0.5">
            {isAdmin
              ? "All marketplace orders across Pakistani C2C seller stores"
              : `Isolated to ${user?.storeName || "your store"} — buyer email, payment secrets, and other stores' items are hidden`}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={currentStatus}
            onChange={(e) => updateFilter("status", e.target.value)}
            className="border border-slate-300 rounded-lg px-3 py-1.5 text-sm bg-white"
          >
            <option value="ALL">All Statuses</option>
            <option value="PENDING_PAYMENT">Pending Payment</option>
            <option value="PLACED">Placed</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>

          <select
            value={currentSort}
            onChange={(e) => updateFilter("sortOrder", e.target.value)}
            className="border border-slate-300 rounded-lg px-3 py-1.5 text-sm bg-white"
          >
            <option value="desc">Newest First</option>
            <option value="asc">Oldest First</option>
          </select>
        </div>
      </div>

      {isLoading ? (
        <Loader />
      ) : emptyOrder ? (
        <div className="bg-white border border-slate-200 rounded-xl flex flex-col items-center justify-center text-slate-600 py-14">
          <FaShoppingCart size={44} className="mb-3 text-slate-400" />
          <h2 className="text-xl font-semibold text-slate-800">No Orders Matching Filter</h2>
          <p className="text-sm text-slate-500 mt-1">
            {currentStatus !== "ALL"
              ? "Try switching the status filter back to All Statuses."
              : "Orders containing your store listings will appear here."}
          </p>
        </div>
      ) : (
        <OrderTable adminOrder={adminOrder} pagination={pagination} isAdmin={isAdmin} />
      )}
    </div>
  );
};

export default Orders;
