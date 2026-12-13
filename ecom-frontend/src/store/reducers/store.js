import { configureStore } from "@reduxjs/toolkit";
import { productReducer } from "./ProductReducer";
import { errorReducer } from "./errorReducer";
import { cartReducer } from "./cartReducer";
import { authReducer } from "./authReducer";
import { paymentMethodReducer } from "./paymentMethodReducer";
import { adminReducer } from "./adminReducer";
import { orderReducer } from "./orderReducer";
import { sellerReducer } from "./sellerReducer";

const safeJsonParse = (key, fallback) => {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
};

const user = safeJsonParse("auth", null);
const cartItems = safeJsonParse("cartItems", []);
const selectedAddress = safeJsonParse("CHECKOUT_ADDRESS", null);
const totalPrice = Array.isArray(cartItems)
  ? cartItems.reduce((sum, item) => sum + Number(item?.specialPrice || 0) * Number(item?.quantity || 0), 0)
  : 0;

const initialState = {
  auth: {
    user,
    selectedUserCheckoutAddress: selectedAddress,
    address: [],
    clientSecret: null,
  },
  carts: {
    cart: Array.isArray(cartItems) ? cartItems : [],
    totalPrice,
    cartId: null,
  },
};

export const store = configureStore({
  reducer: {
    products: productReducer,
    errors: errorReducer,
    carts: cartReducer,
    auth: authReducer,
    payment: paymentMethodReducer,
    admin: adminReducer,
    order: orderReducer,
    seller: sellerReducer,
  },
  preloadedState: initialState,
});

export default store;
