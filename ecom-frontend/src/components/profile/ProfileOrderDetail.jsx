import React, { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api, { extractErrorMessage } from "../../api/api";
import Loader from "../shared/Loader";
import ErrorPage from "../shared/ErrorPage";
import { formatDateTime, formatPrice } from "../../utils/formatPrice";
import toast from "react-hot-toast";
import SandboxCardPayment from "../checkout/SandboxCardPayment";
import { FaArrowLeft } from "react-icons/fa";

const ProfileOrderDetail = () => {
  const { orderId } = useParams();
  const [order, setOrder] = useState(null);
  const [paymentInfo, setPaymentInfo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState(null);
  const [cancelReason, setCancelReason] = useState("");
  const [cancelling, setCancelling] = useState(false);
  const [showPayBox, setShowPayBox] = useState(false);

  const loadOrder = async () => {
    try {
      setLoading(true);
      const [{ data: ordRes }, { data: payRes }] = await Promise.all([
        api.get(`/v1/orders/${orderId}`),
        api.get(`/v1/orders/${orderId}/payment`),
      ]);
      setOrder(ordRes?.data);
      setPaymentInfo(payRes?.data);
      setErrorMessage(null);
    } catch (e) {
      setErrorMessage(extractErrorMessage(e, "Order not found"));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOrder();
  }, [orderId]);

  if (loading) return <Loader />;
  if (errorMessage || !order) return <ErrorPage message={errorMessage || "Order not found"} />;

  const hasShippedOrDelivered = (order.items || []).some(
    (i) => i.fulfilmentStatus === "SHIPPED" || i.fulfilmentStatus === "DELIVERED"
  );
  const canCancel =
    (order.status === "PENDING_PAYMENT" || order.status === "PLACED") && !hasShippedOrDelivered;
  const canPayCard =
    order.status === "PENDING_PAYMENT" && paymentInfo?.method === "CARD" && paymentInfo?.status !== "SUCCEEDED";

  const handleCancelOrder = async () => {
    try {
      setCancelling(true);
      const body = cancelReason.trim() ? { reason: cancelReason.trim() } : {};
      await api.post(`/v1/orders/${order.orderId}/cancellation`, body);
      toast.success("Order cancelled and stock restored.");
      setShowPayBox(false);
      await loadOrder();
    } catch (err) {
      toast.error(extractErrorMessage(err, "Cannot cancel order"));
    } finally {
      setCancelling(false);
    }
  };

  return (
    <div className="space-y-6">
      <Link to="/profile/orders" className="inline-flex items-center gap-2 text-sm font-semibold text-[#0F766E] hover:underline">
        <FaArrowLeft /> Back to My Orders
      </Link>

      <div className="bg-white border border-slate-200 rounded-xl p-6 shadow-xs space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-4">
          <div>
            <h1 className="text-2xl font-bold text-slate-900 font-mono">{order.orderId}</h1>
            <p className="text-xs text-slate-500 mt-0.5">
              Placed: {formatDateTime(order.createdAt)} · Updated: {formatDateTime(order.updatedAt)}
            </p>
          </div>
          <div className="text-right">
            <div className="text-xs uppercase font-semibold text-slate-500">Order Status</div>
            <div className="text-base font-bold text-[#0F2942]">{order.status}</div>
          </div>
        </div>

        {/* Items */}
        <div>
          <h2 className="text-sm font-bold uppercase tracking-wider text-slate-700 mb-3">
            Order Items
          </h2>
          <div className="divide-y divide-slate-100 border border-slate-200 rounded-lg">
            {(order.items || []).map((item) => (
              <div key={item.itemId} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <div className="font-semibold text-slate-900 text-sm">{item.productName}</div>
                  <div className="text-xs text-slate-500 font-mono">
                    {item.itemId} · Product {item.productId} · Store {item.storeId}
                  </div>
                  <div className="text-xs text-slate-600 mt-1">
                    {item.quantity} x {formatPrice(item.unitPrice)}
                  </div>
                </div>
                <div className="flex items-center gap-4">
                  <span className="px-2.5 py-1 rounded-full text-xs font-bold bg-slate-100 text-slate-800">
                    {item.fulfilmentStatus}
                  </span>
                  <span className="font-bold text-slate-900 text-sm">{formatPrice(item.lineTotal)}</span>
                </div>
              </div>
            ))}
          </div>
        </div>

        <div className="grid md:grid-cols-2 gap-6">
          {/* Shipping Address */}
          <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-sm space-y-1">
            <h3 className="font-bold text-slate-900 mb-1">Delivery Address</h3>
            <div>{order.shippingAddress?.recipientName} · {order.shippingAddress?.phone}</div>
            <div>
              {order.shippingAddress?.street}
              {order.shippingAddress?.buildingName ? `, ${order.shippingAddress.buildingName}` : ""}
            </div>
            <div>
              {order.shippingAddress?.city}, {order.shippingAddress?.state} {order.shippingAddress?.postalCode}
            </div>
            <div>{order.shippingAddress?.country}</div>
          </div>

          {/* Payment */}
          <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 text-sm space-y-1.5">
            <h3 className="font-bold text-slate-900 mb-1">Payment Details (E-07)</h3>
            <div><strong>Method:</strong> {paymentInfo?.method}</div>
            <div><strong>Payment Status:</strong> {paymentInfo?.status}</div>
            <div><strong>Amount:</strong> {formatPrice(paymentInfo?.amount)} ({paymentInfo?.currency})</div>
            <div><strong>Last Updated:</strong> {formatDateTime(paymentInfo?.updatedAt)}</div>

            {canPayCard && (
              <button
                type="button"
                onClick={() => setShowPayBox((s) => !s)}
                className="mt-2 bg-[#0F766E] hover:bg-[#0D9488] text-white text-xs font-semibold px-4 py-2 rounded-lg cursor-pointer"
              >
                {showPayBox ? "Hide Payment Box" : "Pay / Retry Card Payment"}
              </button>
            )}
          </div>
        </div>

        {showPayBox && canPayCard && (
          <div className="pt-2">
            <SandboxCardPayment order={order} onPaymentUpdated={loadOrder} />
          </div>
        )}

        {canCancel && (
          <div className="border-t border-slate-200 pt-5 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
            <input
              type="text"
              maxLength={200}
              value={cancelReason}
              onChange={(e) => setCancelReason(e.target.value)}
              placeholder="Optional cancellation reason..."
              className="flex-1 border border-slate-300 rounded-lg px-3 py-2 text-sm"
            />
            <button
              type="button"
              disabled={cancelling}
              onClick={handleCancelOrder}
              className="bg-rose-600 hover:bg-rose-700 text-white text-sm font-semibold px-5 py-2 rounded-lg cursor-pointer"
            >
              {cancelling ? "Cancelling..." : "Cancel Order"}
            </button>
          </div>
        )}
      </div>
    </div>
  );
};

export default ProfileOrderDetail;
