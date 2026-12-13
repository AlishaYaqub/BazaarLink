import { FormControl, FormControlLabel, Radio, RadioGroup } from "@mui/material";
import React, { useEffect } from "react";
import { useDispatch, useSelector } from "react-redux";
import { addPaymentMethod, createUserCart } from "../../store/actions";
import { FaCreditCard, FaMoneyBillWave } from "react-icons/fa";

const PaymentMethod = () => {
  const dispatch = useDispatch();
  const { paymentMethod } = useSelector((state) => state.payment);
  const { cart } = useSelector((state) => state.carts);

  useEffect(() => {
    if (cart && cart.length > 0) {
      const sendCartItems = cart.map((item) => ({
        productId: item.productId,
        quantity: item.quantity,
        acceptedOfferId: item.acceptedOfferId || null,
      }));
      dispatch(createUserCart(sendCartItems));
    }
  }, [dispatch]);

  const paymentMethodHandler = (method) => {
    dispatch(addPaymentMethod(method));
  };

  return (
    <div className="max-w-lg mx-auto p-6 bg-white shadow-xs rounded-xl mt-8 border border-slate-200">
      <h2 className="text-xl font-bold text-slate-900 mb-1">Select Payment Method</h2>
      <p className="text-xs text-slate-500 mb-5">
        Choose Cash on Delivery or our Pakistani Card Sandbox Gateway (PKR)
      </p>

      <FormControl className="w-full">
        <RadioGroup
          aria-label="payment method"
          name="paymentMethod"
          value={paymentMethod || "COD"}
          onChange={(e) => paymentMethodHandler(e.target.value)}
          className="space-y-3"
        >
          <label
            className={`flex items-start gap-3 p-4 rounded-xl border cursor-pointer transition ${
              paymentMethod === "COD"
                ? "border-[#0F766E] bg-teal-50/60"
                : "border-slate-200 hover:border-slate-300"
            }`}
          >
            <FormControlLabel value="COD" control={<Radio color="primary" />} label="" className="m-0" />
            <div className="flex-1">
              <div className="flex items-center gap-2 font-bold text-slate-900 text-sm">
                <FaMoneyBillWave className="text-emerald-700" />
                <span>Cash on Delivery (COD)</span>
              </div>
              <p className="text-xs text-slate-600 mt-1">
                Pay in PKR cash to the courier when your items arrive. Order is placed immediately.
              </p>
            </div>
          </label>

          <label
            className={`flex items-start gap-3 p-4 rounded-xl border cursor-pointer transition ${
              paymentMethod === "CARD"
                ? "border-[#0F766E] bg-teal-50/60"
                : "border-slate-200 hover:border-slate-300"
            }`}
          >
            <FormControlLabel value="CARD" control={<Radio color="primary" />} label="" className="m-0" />
            <div className="flex-1">
              <div className="flex items-center gap-2 font-bold text-slate-900 text-sm">
                <FaCreditCard className="text-[#0F2942]" />
                <span>Card Payment (Pakistani Sandbox Mode)</span>
              </div>
              <p className="text-xs text-slate-600 mt-1">
                Simulated Safepay/HMAC-SHA256 gateway for demonstration. 30-minute payment window.
              </p>
            </div>
          </label>
        </RadioGroup>
      </FormControl>
    </div>
  );
};

export default PaymentMethod;
