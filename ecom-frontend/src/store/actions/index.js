import api, { extractErrorMessage } from "../../api/api";

export const fetchProducts = (queryString = "") => async (dispatch) => {
  try {
    dispatch({ type: "IS_FETCHING" });
    const { data } = await api.get(`/public/products?${queryString}`);
    dispatch({
      type: "FETCH_PRODUCTS",
      payload: data.content,
      pageNumber: data.pageNumber,
      pageSize: data.pageSize,
      totalElements: data.totalElements,
      totalPages: data.totalPages,
      lastPage: data.lastPage,
    });
    dispatch({ type: "IS_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to fetch products"),
    });
  }
};

export const fetchCategories = () => async (dispatch) => {
  try {
    dispatch({ type: "CATEGORY_LOADER" });
    const { data } = await api.get(`/public/categories?pageSize=50`);
    dispatch({
      type: "FETCH_CATEGORIES",
      payload: data.content,
      pageNumber: data.pageNumber,
      pageSize: data.pageSize,
      totalElements: data.totalElements,
      totalPages: data.totalPages,
      lastPage: data.lastPage,
    });
    dispatch({ type: "CATEGORY_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to fetch categories"),
    });
  }
};

export const getUserCart = () => async (dispatch) => {
  try {
    const { data } = await api.get("/carts/users/cart");
    dispatch({
      type: "GET_USER_CART_PRODUCTS",
      payload: data.products || [],
      totalPrice: data.totalPrice || 0,
      cartId: data.cartId,
    });
    localStorage.setItem("cartItems", JSON.stringify(data.products || []));
  } catch (error) {
    console.error("Failed to load user cart", error);
  }
};

export const addToCart = (product, qty = 1, toast) => async (dispatch, getState) => {
  const { user } = getState().auth;
  const { cart } = getState().carts;
  const availableStock = product.availableStock ?? product.quantity ?? 0;

  if (availableStock < qty) {
    toast.error("Requested quantity exceeds available stock.");
    return;
  }

  if (user && user.roles?.includes("ROLE_USER")) {
    try {
      const { data } = await api.post(`/carts/products/${product.productId}/quantity/${qty}`);
      dispatch({
        type: "GET_USER_CART_PRODUCTS",
        payload: data.products || [],
        totalPrice: data.totalPrice,
        cartId: data.cartId,
      });
      localStorage.setItem("cartItems", JSON.stringify(data.products || []));
      toast.success(`${product.productName} added to cart`);
      return;
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not add item to cart"));
      return;
    }
  }

  const existing = cart.find((item) => item.productId === product.productId);
  const newQty = existing ? existing.quantity + qty : qty;
  if (newQty > availableStock) {
    toast.error(`Only ${availableStock} unit(s) in stock.`);
    return;
  }

  dispatch({
    type: "ADD_CART",
    payload: {
      ...product,
      quantity: newQty,
      availableStock,
    },
  });
  localStorage.setItem("cartItems", JSON.stringify(getState().carts.cart));
  toast.success(`${product.productName} added to cart`);
};

export const increaseCartQuantity =
  (item, toast, currentQuantity, setCurrentQuantity) => async (dispatch, getState) => {
    const { user } = getState().auth;
    const { products } = getState().products;
    const found = (products || []).find((p) => p.productId === item.productId);
    const maxStock = item.availableStock ?? found?.availableStock ?? found?.quantity ?? 999;

    if (currentQuantity + 1 > maxStock) {
      toast.error(`Only ${maxStock} unit(s) available in stock.`);
      return;
    }

    const newQuantity = currentQuantity + 1;
    if (user && user.roles?.includes("ROLE_USER")) {
      try {
        const { data } = await api.put(`/cart/products/${item.productId}/quantity/increase`);
        setCurrentQuantity(newQuantity);
        dispatch({
          type: "GET_USER_CART_PRODUCTS",
          payload: data.products || [],
          totalPrice: data.totalPrice,
          cartId: data.cartId,
        });
        localStorage.setItem("cartItems", JSON.stringify(data.products || []));
        return;
      } catch (error) {
        toast.error(extractErrorMessage(error, "Could not increase quantity"));
        return;
      }
    }

    setCurrentQuantity(newQuantity);
    dispatch({
      type: "ADD_CART",
      payload: { ...item, quantity: newQuantity, availableStock: maxStock },
    });
    localStorage.setItem("cartItems", JSON.stringify(getState().carts.cart));
  };

export const decreaseCartQuantity =
  (item, newQuantity, toast) => async (dispatch, getState) => {
    const { user } = getState().auth;
    if (user && user.roles?.includes("ROLE_USER")) {
      try {
        const { data } = await api.put(`/cart/products/${item.productId}/quantity/delete`);
        dispatch({
          type: "GET_USER_CART_PRODUCTS",
          payload: data.products || [],
          totalPrice: data.totalPrice,
          cartId: data.cartId,
        });
        localStorage.setItem("cartItems", JSON.stringify(data.products || []));
        return;
      } catch (error) {
        toast?.error(extractErrorMessage(error, "Could not update quantity"));
        return;
      }
    }
    dispatch({
      type: "ADD_CART",
      payload: { ...item, quantity: newQuantity },
    });
    localStorage.setItem("cartItems", JSON.stringify(getState().carts.cart));
  };

export const removeFromCart = (item, toast) => async (dispatch, getState) => {
  const { user } = getState().auth;
  const { cartId } = getState().carts;
  if (user && user.roles?.includes("ROLE_USER") && cartId) {
    try {
      await api.delete(`/carts/${cartId}/product/${item.productId}`);
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not remove item"));
      return;
    }
  }
  dispatch({ type: "REMOVE_CART", payload: item });
  localStorage.setItem("cartItems", JSON.stringify(getState().carts.cart));
  toast.success(`${item.productName} removed from cart`);
};

export const authenticateSignInUser =
  (sendData, toast, reset, navigate, setLoader) => async (dispatch, getState) => {
    try {
      setLoader(true);
      const { data } = await api.post("/auth/signin", sendData);
      dispatch({ type: "LOGIN_USER", payload: data });
      localStorage.setItem("auth", JSON.stringify(data));

      if (data?.roles?.includes("ROLE_USER") && !data?.roles?.includes("ROLE_ADMIN") && !data?.roles?.includes("ROLE_SELLER")) {
        const localCart = getState().carts.cart || [];
        if (localCart.length > 0) {
          try {
            await api.post(
              "/cart/create",
              localCart.map((c) => ({
                productId: c.productId,
                quantity: c.quantity,
                acceptedOfferId: c.acceptedOfferId || null,
              }))
            );
          } catch {
            // fallback to backend cart
          }
        }
        await dispatch(getUserCart());
      } else {
        dispatch({ type: "CLEAR_CART" });
        localStorage.removeItem("cartItems");
      }

      reset();
      toast.success(`Welcome back, ${data.fullName || data.username}!`);
      if (data?.roles?.includes("ROLE_ADMIN")) {
        navigate("/admin");
      } else if (data?.roles?.includes("ROLE_SELLER")) {
        navigate("/seller");
      } else {
        navigate("/");
      }
    } catch (error) {
      toast.error(extractErrorMessage(error, "Invalid username or password"));
    } finally {
      setLoader(false);
    }
  };

export const registerNewUser =
  (sendData, toast, reset, navigate, setLoader) => async () => {
    try {
      setLoader(true);
      const { data } = await api.post("/auth/signup", sendData);
      reset();
      toast.success(data?.message || "Account registered successfully!");
      navigate("/login");
    } catch (error) {
      toast.error(extractErrorMessage(error, "Registration failed"));
    } finally {
      setLoader(false);
    }
  };

export const logOutUser = (navigate) => async (dispatch) => {
  try {
    await api.post("/auth/signout");
  } catch {
    // ignore network error during logout
  }
  dispatch({ type: "LOG_OUT" });
  dispatch({ type: "CLEAR_CART" });
  localStorage.removeItem("auth");
  localStorage.removeItem("cartItems");
  localStorage.removeItem("CHECKOUT_ADDRESS");
  localStorage.removeItem("client-secret");
  navigate("/login");
};

export const getUserAddresses = () => async (dispatch) => {
  try {
    dispatch({ type: "IS_FETCHING" });
    const { data } = await api.get(`/users/addresses`);
    dispatch({ type: "USER_ADDRESS", payload: data });
    dispatch({ type: "IS_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to fetch saved addresses"),
    });
  }
};

export const addUpdateUserAddress =
  (sendData, toast, addressId, setOpenAddressModal) => async (dispatch) => {
    dispatch({ type: "BUTTON_LOADER" });
    try {
      if (!addressId) {
        const { data } = await api.post("/addresses", sendData);
        dispatch(selectUserCheckoutAddress(data));
      } else {
        const { data } = await api.put(`/addresses/${addressId}`, sendData);
        dispatch(selectUserCheckoutAddress(data));
      }
      await dispatch(getUserAddresses());
      toast.success("Delivery address saved");
      dispatch({ type: "IS_SUCCESS" });
      setOpenAddressModal(false);
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not save address"));
      dispatch({ type: "IS_ERROR", payload: null });
    }
  };

export const deleteUserAddress =
  (toast, addressId, setOpenDeleteModal) => async (dispatch) => {
    try {
      dispatch({ type: "BUTTON_LOADER" });
      await api.delete(`/addresses/${addressId}`);
      dispatch({ type: "IS_SUCCESS" });
      await dispatch(getUserAddresses());
      dispatch(clearCheckoutAddress());
      toast.success("Address deleted");
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not delete address"));
      dispatch({ type: "IS_ERROR", payload: null });
    } finally {
      setOpenDeleteModal(false);
    }
  };

export const clearCheckoutAddress = () => {
  localStorage.removeItem("CHECKOUT_ADDRESS");
  return { type: "REMOVE_CHECKOUT_ADDRESS" };
};

export const selectUserCheckoutAddress = (address) => {
  localStorage.setItem("CHECKOUT_ADDRESS", JSON.stringify(address));
  return {
    type: "SELECT_CHECKOUT_ADDRESS",
    payload: address,
  };
};

export const addPaymentMethod = (method) => ({
  type: "ADD_PAYMENT_METHOD",
  payload: method,
});

export const createUserCart = (sendCartItems) => async (dispatch) => {
  try {
    dispatch({ type: "IS_FETCHING" });
    await api.post("/cart/create", sendCartItems);
    await dispatch(getUserCart());
    dispatch({ type: "IS_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to synchronize cart"),
    });
  }
};

// Assignment 01 /api/v1 Order & Payment API Actions
export const getOrdersForDashboard = (queryString = "page=1&pageSize=20&sortBy=createdAt&sortOrder=desc") =>
  async (dispatch) => {
    try {
      dispatch({ type: "IS_FETCHING" });
      const { data } = await api.get(`/v1/orders?${queryString}`);
      dispatch({
        type: "GET_ADMIN_ORDERS",
        payload: data.data || [],
        pageNumber: (data.meta?.page || 1) - 1,
        pageSize: data.meta?.pageSize || 20,
        totalElements: data.meta?.totalItems || 0,
        totalPages: data.meta?.totalPages || 0,
        lastPage: (data.meta?.page || 1) >= (data.meta?.totalPages || 1),
      });
      dispatch({ type: "IS_SUCCESS" });
    } catch (error) {
      dispatch({
        type: "IS_ERROR",
        payload: extractErrorMessage(error, "Failed to load orders"),
      });
    }
  };

export const updateOrderItemFulfilmentV1 =
  (orderId, itemId, fulfilmentStatus, toast, setLoader, refreshQuery = "page=1&pageSize=20") =>
  async (dispatch) => {
    try {
      setLoader(true);
      await api.patch(`/v1/orders/${orderId}/items/${itemId}`, { fulfilmentStatus });
      toast.success(`Item ${itemId} marked ${fulfilmentStatus}`);
      await dispatch(getOrdersForDashboard(refreshQuery));
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not update item status"));
    } finally {
      setLoader(false);
    }
  };

export const analyticsAction = () => async (dispatch) => {
  try {
    dispatch({ type: "IS_FETCHING" });
    const { data } = await api.get("/admin/app/analytics");
    dispatch({ type: "FETCH_ANALYTICS", payload: data });
    dispatch({ type: "IS_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to fetch analytics"),
    });
  }
};

export const dashboardProductsAction =
  (queryString = "pageNumber=0&pageSize=12", isAdmin = false) =>
  async (dispatch) => {
    try {
      dispatch({ type: "IS_FETCHING" });
      const endpoint = isAdmin ? "/admin/products" : "/seller/products";
      const { data } = await api.get(`${endpoint}?${queryString}`);
      dispatch({
        type: "FETCH_PRODUCTS",
        payload: data.content,
        pageNumber: data.pageNumber,
        pageSize: data.pageSize,
        totalElements: data.totalElements,
        totalPages: data.totalPages,
        lastPage: data.lastPage,
      });
      dispatch({ type: "IS_SUCCESS" });
    } catch (error) {
      dispatch({
        type: "IS_ERROR",
        payload: extractErrorMessage(error, "Failed to fetch dashboard products"),
      });
    }
  };

export const addNewProductFromDashboard =
  (sendData, toast, reset, setLoader, setOpen, isAdmin) => async (dispatch) => {
    try {
      setLoader(true);
      const endpoint = isAdmin ? "/admin/categories/" : "/seller/categories/";
      await api.post(`${endpoint}${sendData.categoryId}/product`, sendData);
      toast.success("Product created successfully");
      reset();
      setOpen(false);
      await dispatch(dashboardProductsAction("pageNumber=0&pageSize=12", isAdmin));
    } catch (error) {
      toast.error(extractErrorMessage(error, "Product creation failed"));
    } finally {
      setLoader(false);
    }
  };

export const updateProductFromDashboard =
  (sendData, toast, reset, setLoader, setOpen, isAdmin) => async (dispatch) => {
    try {
      setLoader(true);
      const endpoint = isAdmin ? "/admin/products/" : "/seller/products/";
      await api.put(`${endpoint}${sendData.id}`, sendData);
      toast.success("Product updated successfully");
      reset();
      setOpen(false);
      await dispatch(dashboardProductsAction("pageNumber=0&pageSize=12", isAdmin));
    } catch (error) {
      toast.error(extractErrorMessage(error, "Product update failed"));
    } finally {
      setLoader(false);
    }
  };

export const deleteProduct =
  (setLoader, productId, toast, setOpenDeleteModal, isAdmin) => async (dispatch) => {
    try {
      setLoader(true);
      const endpoint = isAdmin ? "/admin/products/" : "/seller/products/";
      await api.delete(`${endpoint}${productId}`);
      toast.success("Listing removed");
      setOpenDeleteModal(false);
      await dispatch(dashboardProductsAction("pageNumber=0&pageSize=12", isAdmin));
    } catch (error) {
      toast.error(extractErrorMessage(error, "Could not remove listing"));
    } finally {
      setLoader(false);
    }
  };

export const updateProductImageFromDashboard =
  (formData, productId, toast, setLoader, setOpen, isAdmin) => async (dispatch) => {
    try {
      setLoader(true);
      const endpoint = isAdmin ? "/admin/products/" : "/seller/products/";
      await api.put(`${endpoint}${productId}/image`, formData);
      toast.success("Product image updated");
      setOpen(false);
      await dispatch(dashboardProductsAction("pageNumber=0&pageSize=12", isAdmin));
    } catch (error) {
      toast.error(extractErrorMessage(error, "Image upload failed"));
    } finally {
      setLoader(false);
    }
  };

export const getAllCategoriesDashboard = (queryString = "pageNumber=0&pageSize=20") =>
  async (dispatch) => {
    dispatch({ type: "CATEGORY_LOADER" });
    try {
      const { data } = await api.get(`/public/categories?${queryString}`);
      dispatch({
        type: "FETCH_CATEGORIES",
        payload: data.content,
        pageNumber: data.pageNumber,
        pageSize: data.pageSize,
        totalElements: data.totalElements,
        totalPages: data.totalPages,
        lastPage: data.lastPage,
      });
      dispatch({ type: "CATEGORY_SUCCESS" });
    } catch (error) {
      dispatch({
        type: "IS_ERROR",
        payload: extractErrorMessage(error, "Failed to fetch categories"),
      });
    }
  };

export const createCategoryDashboardAction =
  (sendData, setOpen, reset, toast) => async (dispatch) => {
    try {
      dispatch({ type: "CATEGORY_LOADER" });
      await api.post("/admin/categories", sendData);
      dispatch({ type: "CATEGORY_SUCCESS" });
      reset();
      toast.success("Category created");
      setOpen(false);
      await dispatch(getAllCategoriesDashboard());
    } catch (error) {
      toast.error(extractErrorMessage(error, "Failed to create category"));
      dispatch({ type: "IS_ERROR", payload: null });
    }
  };

export const updateCategoryDashboardAction =
  (sendData, setOpen, categoryID, reset, toast) => async (dispatch) => {
    try {
      dispatch({ type: "CATEGORY_LOADER" });
      await api.put(`/admin/categories/${categoryID}`, sendData);
      dispatch({ type: "CATEGORY_SUCCESS" });
      reset();
      toast.success("Category updated");
      setOpen(false);
      await dispatch(getAllCategoriesDashboard());
    } catch (error) {
      toast.error(extractErrorMessage(error, "Failed to update category"));
      dispatch({ type: "IS_ERROR", payload: null });
    }
  };

export const deleteCategoryDashboardAction =
  (setOpen, categoryID, toast) => async (dispatch) => {
    try {
      dispatch({ type: "CATEGORY_LOADER" });
      await api.delete(`/admin/categories/${categoryID}`);
      dispatch({ type: "CATEGORY_SUCCESS" });
      toast.success("Category deleted");
      setOpen(false);
      await dispatch(getAllCategoriesDashboard());
    } catch (error) {
      toast.error(extractErrorMessage(error, "Failed to delete category"));
      dispatch({ type: "IS_ERROR", payload: null });
    }
  };

export const getAllSellersDashboard = (queryString = "pageNumber=0") => async (dispatch) => {
  try {
    dispatch({ type: "IS_FETCHING" });
    const { data } = await api.get(`/auth/sellers?${queryString}`);
    dispatch({
      type: "GET_SELLERS",
      payload: data.content,
      pageNumber: data.pageNumber,
      pageSize: data.pageSize,
      totalElements: data.totalElements,
      totalPages: data.totalPages,
      lastPage: data.lastPage,
    });
    dispatch({ type: "IS_SUCCESS" });
  } catch (error) {
    dispatch({
      type: "IS_ERROR",
      payload: extractErrorMessage(error, "Failed to fetch sellers"),
    });
  }
};

export const addNewDashboardSeller =
  (sendData, toast, reset, setOpen, setLoader) => async (dispatch) => {
    try {
      setLoader(true);
      await api.post("/v1/admin/sellers", sendData);
      reset();
      toast.success("Seller and store created successfully");
      setOpen(false);
      await dispatch(getAllSellersDashboard());
    } catch (error) {
      toast.error(extractErrorMessage(error, "Failed to add seller"));
    } finally {
      setLoader(false);
    }
  };
