const computeTotal = (items) =>
  (items || []).reduce(
    (sum, item) => sum + Number(item?.specialPrice || 0) * Number(item?.quantity || 0),
    0
  );

const initialState = {
  cart: [],
  totalPrice: 0,
  cartId: null,
};

export const cartReducer = (state = initialState, action) => {
  switch (action.type) {
    case "ADD_CART": {
      const productToAdd = action.payload;
      const existing = state.cart.find((item) => item.productId === productToAdd.productId);
      const nextCart = existing
        ? state.cart.map((item) =>
            item.productId === productToAdd.productId ? productToAdd : item
          )
        : [...state.cart, productToAdd];
      return {
        ...state,
        cart: nextCart,
        totalPrice: computeTotal(nextCart),
      };
    }
    case "REMOVE_CART": {
      const nextCart = state.cart.filter((item) => item.productId !== action.payload.productId);
      return {
        ...state,
        cart: nextCart,
        totalPrice: computeTotal(nextCart),
      };
    }
    case "GET_USER_CART_PRODUCTS":
      return {
        ...state,
        cart: action.payload || [],
        totalPrice:
          action.totalPrice !== undefined
            ? Number(action.totalPrice)
            : computeTotal(action.payload || []),
        cartId: action.cartId || null,
      };
    case "CLEAR_CART":
      return { cart: [], totalPrice: 0, cartId: null };
    default:
      return state;
  }
};
