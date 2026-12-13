import React, { useEffect, useState } from "react";
import api, { extractErrorMessage } from "../../../api/api";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";
import { formatDateTime, formatPrice } from "../../../utils/formatPrice";

const PAYMENT_BADGE = {
  SUCCEEDED: "bg-emerald-100 text-emerald-800",
  PENDING: "bg-amber-100 text-amber-800",
  FAILED: "bg-rose-100 text-rose-800",
  EXPIRED: "bg-slate-200 text-slate-700",
  NOT_REQUIRED: "bg-blue-100 text-blue-800",
};

const AdminPayments = () => {
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);

  useEffect(() => {
    (async () => {
      try {
        setLoading(true);
        const { data } = await api.get("/v1/admin/payments");
        setPayments(data?.data || []);
        setErrorMessage(null);
      } catch (e) {
        setErrorMessage(extractErrorMessage(e, "Failed to load payment records"));
      } finally {
        setLoading(false);
      }
    })();
  }, []);

  if (loading) return <Loader />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="space-y-5">
      <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
        <h1 className="text-2xl font-bold text-slate-900">Payment Oversight</h1>
        <p className="text-xs text-slate-500 mt-0.5">
          All PKR Cash on Delivery (COD) and BazaarLink Pakistan Sandbox Card transactions ({payments.length})
        </p>
      </div>

      <div className="bg-white border border-slate-200 rounded-xl shadow-xs overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-600">
            <tr>
              <th className="py-3 px-4">Order ID</th>
              <th className="py-3 px-4">Customer</th>
              <th className="py-3 px-4">Method</th>
              <th className="py-3 px-4">Status</th>
              <th className="py-3 px-4 text-right">Amount (PKR)</th>
              <th className="py-3 px-4">Provider / Ref</th>
              <th className="py-3 px-4">Updated At</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {payments.map((p) => (
              <tr key={p.paymentId} className="hover:bg-slate-50/60">
                <td className="py-3 px-4 font-mono text-xs font-semibold text-slate-900">{p.orderId}</td>
                <td className="py-3 px-4 font-mono text-xs text-slate-600">{p.customerId}</td>
                <td className="py-3 px-4 font-semibold text-slate-800">{p.method}</td>
                <td className="py-3 px-4">
                  <span
                    className={`px-2 py-0.5 rounded-full text-xs font-semibold ${
                      PAYMENT_BADGE[p.status] || "bg-slate-100 text-slate-700"
                    }`}
                  >
                    {p.status}
                  </span>
                </td>
                <td className="py-3 px-4 text-right font-semibold text-slate-900">
                  {formatPrice(p.amount)}
                </td>
                <td className="py-3 px-4 text-xs text-slate-600">
                  <div>{p.provider || "-"}</div>
                  <div className="font-mono text-[11px] text-slate-500">{p.gatewayReference || "-"}</div>
                </td>
                <td className="py-3 px-4 text-xs text-slate-600">{formatDateTime(p.updatedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default AdminPayments;
