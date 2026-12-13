const initialState = {
  products: [],
  categories: [],
  pagination: {},
  categoryPagination: {},
};

export const productReducer = (state = initialState, action) => {
  switch (action.type) {
    case "FETCH_PRODUCTS":
      return {
        ...state,
        products: action.payload || [],
        pagination: {
          pageNumber: action.pageNumber ?? 0,
          pageSize: action.pageSize ?? 12,
          totalElements: action.totalElements ?? 0,
          totalPages: action.totalPages ?? 0,
          lastPage: action.lastPage ?? true,
        },
      };

    case "FETCH_CATEGORIES":
      return {
        ...state,
        categories: action.payload || [],
        categoryPagination: {
          pageNumber: action.pageNumber ?? 0,
          pageSize: action.pageSize ?? 12,
          totalElements: action.totalElements ?? 0,
          totalPages: action.totalPages ?? 0,
          lastPage: action.lastPage ?? true,
        },
      };

    default:
      return state;
  }
};
