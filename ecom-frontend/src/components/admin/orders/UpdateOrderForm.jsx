import React, { useState } from "react";
import { useDispatch } from "react-redux";
import { useSearchParams } from "react-router-dom";
import toast from "react-hot-toast";
import {
  getOrdersForDashboard,
  updateOrderItemFulfilmentV1,
} from "../../../store/actions";
import api, { extractErrorMessage } from "../../../api/api";
import { formatDateTime, formatPrice } from "../../../utils/formatPrice";
import Spinners from "../../shared/Spinners";

const NEXT_FULFILMENT = {
  PENDING: "PROCESSING",
  PROCESSING: "SHIPPED",
  SHIPPED: "DELIVERED",
};

const NEXT_LABEL = {
  PENDING: "Mark Processing",
  PROCESSING: "Mark Shipped",
  SHIPPED: "Mark Delivered",
};

const ITEM_BADGE = {
  PENDING: "bg-amber-100 text-amber-800",
  PROCESSING: "bg-indigo-100 text-indigo-800",
  SHIPPED: "bg-blue-100 text-blue-800",
  DELIVERED: "bg-emerald-100 text-emerald-800",
  CANCELLED: "bg-rose-100 text-rose-800",
};

const UpdateOrderForm = ({ setOpen, order, loader, setLoader, isAdmin }) => {
  const dispatch = useDispatch();
  const [searchParams] = useSearchParams();
  const [cancelReason, setCancelReason] = useState("");

  const refreshQuery = (() => {
    const p = new URLSearchParams();
    p.set("page", searchParams.get("page") || "1");
    p.set("pageSize", "20");
    p.set("sortBy", searchParams.get("sortBy") || "createdAt");
    p.set("sortOrder", searchParams.get("sortOrder") || "desc");
    if (searchParams.get("status")) p.set("status", searchParams.get("status"));
    return p.toString();
  })();

  const handleAdvanceItem = (item) => {
    const nextStatus = NEXT_FULFILMENT[item.fulfilmentStatus];
    if (!nextStatus) return;
    dispatch(
      updateOrderItemFulfilmentV1(
        order.orderId,
        item.itemId,
        nextStatus,
        toast,
        setLoader,
        refreshQuery
      )
    );
  };

  const canAdminCancel =
    isAdmin &&
    (order.status === "PENDING_PAYMENT" || order.status === "PLACED") &&
    !(order.items || []).some(
      (i) => i.fulfilmentStatus === "SHIPPED" || i.fulfilmentStatus === "DELIVERED"
    );

  const handleAdminCancel = async () => {
    try {
      setLoader(true);
      await api.post(`/v1/orders/${order.orderId}/cancellation`, {
        reason: cancelReason || "Cancelled by platform administrator",
      });
      toast.success(`Order ${order.orderId} cancelled and eligible stock restored`);
      await dispatch(getOrdersForDashboard(refreshQuery));
    } catch (err) {
      toast.error(extractErrorMessage(err, "Cancellation failed"));
    } finally {
      setLoader(false);
    }
  };

  const canTransitionItems =
    order.status !== "PENDING_PAYMENT" && order.status !== "CANCELLED";

  return (
    <div className="py-5 space-y-6">
      <div className="bg-slate-50 border border-slate-200 rounded-lg p-4 grid sm:grid-cols-2 gap-3 text-sm">
        <div>
          <p className="text-xs text-slate-500">Order Status</p>
          <p className="font-bold text-slate-900">{order.status}</p>
        </div>
        <div>
          <p className="text-xs text-slate-500">Placed At</p>
          <p className="font-medium text-slate-800">{formatDateTime(order.createdAt)}</p>
        </div>

        {isAdmin ? (
          <>
            <div>
              <p className="text-xs text-slate-500">Customer</p>
              <p className="font-medium text-slate-800">
                {order.customer?.customerId} · {order.customer?.email}
              </p>
            </div>
            <div>
              <p className="text-xs text-slate-500">Payment & Total</p>
              <p className="font-semibold text-slate-900">
                {order.payment?.method} ({order.payment?.status}) · {formatPrice(order.totalAmount)}
              </p>
            </div>
          </>
        ) : (
          <div className="sm:col-span-2">
            <p className="text-xs text-slate-500">Own-Store Subtotal</p>
            <p className="font-bold text-emerald-800 text-base">
              {formatPrice(order.sellerSubtotal)}
            </p>
          </div>
        )}

        {order.shippingAddress && (
          <div className="sm:col-span-2 pt-2 border-t border-slate-200">
            <p className="text-xs text-slate-500">Shipping Address</p>
            <p className="text-slate-800">
              {order.shippingAddress.recipientName} ({order.shippingAddress.phone}) —{" "}
              {order.shippingAddress.street}, {order.shippingAddress.city},{" "}
              {order.shippingAddress.state}
            </p>
          </div>
        )}
      </div>

      {!canTransitionItems && (
        <div className="p-3 rounded-lg bg-amber-50 border border-amber-200 text-xs text-amber-900">
          Item fulfilment transitions are blocked while order status is{" "}
          <strong>{order.status}</strong> (BR-10 / BR-11).
        </div>
      )}

      <div className="space-y-3">
        <h3 className="font-bold text-slate-900 text-sm">
          {isAdmin ? "Order Line Items" : "Your Store Line Items"}
        </h3>
        {(order.items || []).map((item) => {
          const next = NEXT_FULFILMENT[item.fulfilmentStatus];
          return (
            <div
              key={item.itemId}
              className="border border-slate-200 rounded-lg p-3.5 flex flex-wrap items-center justify-between gap-3"
            >
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-mono text-xs text-slate-500">{item.itemId}</span>
                  <span className="font-semibold text-slate-900 text-sm">{item.productName}</span>
                  {isAdmin && (
                    <span className="text-xs bg-slate-100 text-slate-700 px-2 py-0.5 rounded font-mono">
                      {item.storeId}
                    </span>
                  )}
                </div>
                <p className="text-xs text-slate-600 mt-1">
                  Qty {item.quantity} × {formatPrice(item.unitPrice)} ={" "}
                  <strong>{formatPrice(item.lineTotal)}</strong>
                </p>
              </div>

              <div className="flex items-center gap-2">
                <span
                  className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                    ITEM_BADGE[item.fulfilmentStatus] || "bg-slate-100 text-slate-700"
                  }`}
                >
                  {item.fulfilmentStatus}
                </span>
                {next && canTransitionItems && (
                  <button
                    type="button"
                    disabled={loader}
                    onClick={() => handleAdvanceItem(item)}
                    className="bg-[#0F766E] hover:bg-[#0d655e] text-white text-xs font-semibold px-3 py-1.5 rounded-md cursor-pointer disabled:opacity-50"
                  >
                    {loader ? "Updating..." : NEXT_LABEL[item.fulfilmentStatus]}
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {canAdminCancel && (
        <div className="border-t border-slate-200 pt-4 space-y-2">
          <h4 className="text-sm font-bold text-rose-800">Administrator Cancellation</h4>
          <p className="text-xs text-slate-600">
            Cancelling restores reserved stock to every store item in this order (BR-09).
          </p>
          <div className="flex flex-wrap gap-2">
            <input
              type="text"
              value={cancelReason}
              onChange={(e) => setCancelReason(e.target.value)}
              placeholder="Optional cancellation reason"
              className="flex-1 min-w-[200px] border border-slate-300 rounded-md px-3 py-1.5 text-sm"
            />
            <button
              type="button"
              disabled={loader}
              onClick={handleAdminCancel}
              className="bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold px-4 py-2 rounded-md cursor-pointer disabled:opacity-50"
            >
              {loader ? <Spinners /> : "Cancel Order"}
            </button>
          </div>
        </div>
      )}

      <div className="flex justify-end pt-2 border-t border-slate-200">
        <button
          type="button"
          onClick={() => setOpen(false)}
          className="border border-slate-300 text-slate-700 px-4 py-2 rounded-md text-sm font-medium hover:bg-slate-50 cursor-pointer"
        >
          Close
        </button>
      </div>
    </div>
  );
};

export default UpdateOrderForm;
