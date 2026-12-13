import { MdArrowBack, MdShoppingCart } from "react-icons/md";
import { useSelector } from "react-redux";
import { Link, Navigate } from "react-router-dom";
import ItemContent from "./ItemContent";
import CartEmpty from "./CartEmpty";
import { formatPrice } from "../../utils/formatPrice";
import { getEffectiveRole } from "../../utils/role";

const Cart = () => {
  const { cart } = useSelector((state) => state.carts);
  const { user } = useSelector((state) => state.auth);
  const role = getEffectiveRole(user);

  if (role === "ADMIN" || role === "SELLER") {
    return <Navigate to="/" replace />;
  }

  const subtotal = (cart || []).reduce(
    (acc, cur) => acc + Number(cur?.specialPrice ?? cur?.price ?? 0) * Number(cur?.quantity || 0),
    0
  );

  if (!cart || cart.length === 0) return <CartEmpty />;

  return (
    <div className="max-w-6xl mx-auto lg:px-8 sm:px-6 px-4 py-10">
      <div className="flex flex-col items-center mb-10">
        <h1 className="text-3xl font-bold text-slate-900 flex items-center gap-3">
          <MdShoppingCart size={32} className="text-[#0F766E]" />
          Your Shopping Cart
        </h1>
        <p className="text-sm text-slate-600 mt-1">
          Review items from one or more BazaarLink sellers before checkout
        </p>
      </div>

      <div className="bg-white border border-slate-200 rounded-xl shadow-xs overflow-hidden">
        <div className="hidden md:grid grid-cols-5 gap-4 px-6 py-3 bg-slate-50 border-b border-slate-200 text-xs font-bold uppercase tracking-wider text-slate-600">
          <div className="col-span-2">Product</div>
          <div className="text-center">Unit Price</div>
          <div className="text-center">Quantity</div>
          <div className="text-right">Line Total</div>
        </div>

        <div className="divide-y divide-slate-100">
          {cart.map((item) => (
            <ItemContent key={item.productId} {...item} />
          ))}
        </div>
      </div>

      <div className="mt-6 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4 bg-white border border-slate-200 rounded-xl p-6 shadow-xs">
        <Link className="inline-flex gap-2 items-center text-sm font-semibold text-[#0F766E] hover:underline" to="/products">
          <MdArrowBack />
          <span>Continue Shopping</span>
        </Link>

        <div className="flex flex-col sm:items-end gap-2">
          <div className="flex items-center gap-6 text-lg font-bold text-slate-900">
            <span>Subtotal</span>
            <span>{formatPrice(subtotal)}</span>
          </div>
          <p className="text-xs text-slate-500">
            Final total is verified server-side in PKR when placing your order.
          </p>
          <Link to="/checkout" className="mt-1">
            <button
              type="button"
              className="font-semibold w-full sm:w-[260px] py-2.5 px-5 rounded-lg bg-[#0F766E] hover:bg-[#0D9488] text-white flex items-center justify-center gap-2 transition cursor-pointer"
            >
              <MdShoppingCart size={18} />
              Proceed to Checkout
            </button>
          </Link>
        </div>
      </div>
    </div>
  );
};

export default Cart;
