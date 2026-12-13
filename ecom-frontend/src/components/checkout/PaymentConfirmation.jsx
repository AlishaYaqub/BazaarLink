import React from "react";
import { FaCheckCircle } from "react-icons/fa";
import { Link, useSearchParams } from "react-router-dom";

const PaymentConfirmation = () => {
  const [searchParams] = useSearchParams();
  const orderId = searchParams.get("orderId");

  return (
    <div className="min-h-[calc(100vh-140px)] flex items-center justify-center bg-[#F8FAFC] px-4 py-12">
      <div className="bg-white p-8 rounded-2xl shadow-sm text-center max-w-md w-full border border-slate-200 space-y-4">
        <div className="text-emerald-600 flex justify-center">
          <FaCheckCircle size={56} />
        </div>
        <h2 className="text-2xl font-bold text-slate-900">Order &amp; Payment Confirmed</h2>
        <p className="text-sm text-slate-600">
          {orderId
            ? `Your BazaarLink order ${orderId} has been recorded in PKR.`
            : "Your BazaarLink order has been placed. Track item fulfilment from your account."}
        </p>
        <div className="flex flex-col sm:flex-row gap-3 pt-2 justify-center">
          <Link
            to={orderId ? `/profile/orders/${orderId}` : "/profile/orders"}
            className="bg-[#0F2942] hover:bg-slate-800 text-white px-5 py-2.5 rounded-lg text-sm font-semibold"
          >
            View Order Details
          </Link>
          <Link
            to="/products"
            className="border border-slate-300 hover:bg-slate-50 text-slate-700 px-5 py-2.5 rounded-lg text-sm font-medium"
          >
            Continue Shopping
          </Link>
        </div>
      </div>
    </div>
  );
};

export default PaymentConfirmation;
