import React from "react";
import { formatPrice } from "../../utils/formatPrice";
import { resolveImageUrl } from "../../api/api";

const OrderSummary = ({ totalPrice, cart, address, paymentMethod }) => {
  return (
    <div className="max-w-5xl mx-auto px-4 mb-24">
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <div className="lg:col-span-8 space-y-4">
          <div className="bg-white p-5 border border-slate-200 rounded-xl shadow-xs">
            <h2 className="text-lg font-bold text-slate-900 mb-3">Delivery Address</h2>
            <div className="text-sm text-slate-700 space-y-1">
              <div><strong>Recipient:</strong> {address?.recipientName} ({address?.phone})</div>
              <div>
                <strong>Address:</strong> {address?.street}
                {address?.buildingName ? `, ${address.buildingName}` : ""}, {address?.city},{" "}
                {address?.state} {address?.postalCode}, {address?.country}
              </div>
              <div className="text-xs font-mono text-slate-500">Address ID: {address?.publicId}</div>
            </div>
          </div>

          <div className="bg-white p-5 border border-slate-200 rounded-xl shadow-xs">
            <h2 className="text-lg font-bold text-slate-900 mb-2">Payment Method</h2>
            <p className="text-sm font-semibold text-[#0F766E]">
              {paymentMethod === "CARD"
                ? "CARD (BazaarLink Sandbox Payment Gateway)"
                : "COD (Cash on Delivery - PKR)"}
            </p>
          </div>

          <div className="bg-white p-5 border border-slate-200 rounded-xl shadow-xs">
            <h2 className="text-lg font-bold text-slate-900 mb-3">Order Items</h2>
            <div className="divide-y divide-slate-100">
              {(cart || []).map((item) => {
                const unit = Number(item?.specialPrice ?? item?.price ?? 0);
                return (
                  <div key={item?.productId} className="flex items-center justify-between py-3 gap-4">
                    <div className="flex items-center gap-3 min-w-0">
                      <img
                        src={resolveImageUrl(item?.image)}
                        alt={item?.productName}
                        className="w-12 h-12 rounded-md object-cover border border-slate-200 shrink-0"
                      />
                      <div className="min-w-0">
                        <p className="text-sm font-semibold text-slate-900 truncate">{item?.productName}</p>
                        <p className="text-xs text-slate-500">
                          {item?.quantity} x {formatPrice(unit)}
                        </p>
                      </div>
                    </div>
                    <div className="text-sm font-bold text-slate-900 shrink-0">
                      {formatPrice(unit * Number(item?.quantity || 0))}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>

        <div className="lg:col-span-4">
          <div className="bg-white border border-slate-200 rounded-xl shadow-xs p-5 space-y-3">
            <h2 className="text-lg font-bold text-slate-900">Server-Verified Summary</h2>
            <div className="space-y-2 text-sm text-slate-700 pt-2 border-t border-slate-100">
              <div className="flex justify-between">
                <span>Items Subtotal</span>
                <span>{formatPrice(totalPrice)}</span>
              </div>
              <div className="flex justify-between">
                <span>Platform Delivery Fee</span>
                <span>PKR 0.00</span>
              </div>
              <div className="flex justify-between font-bold text-base text-slate-900 pt-2 border-t border-slate-200">
                <span>Total (PKR)</span>
                <span>{formatPrice(totalPrice)}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default OrderSummary;
