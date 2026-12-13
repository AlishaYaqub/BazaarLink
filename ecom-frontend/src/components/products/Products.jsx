import { FaBoxOpen, FaExclamationTriangle } from "react-icons/fa";
import ProductCard from "../shared/ProductCard";
import { useDispatch, useSelector } from "react-redux";
import { useEffect } from "react";
import { fetchCategories } from "../../store/actions";
import Filter from "./Filter";
import useProductFilter from "../../hooks/useProductFilter";
import Loader from "../shared/Loader";
import Paginations from "../shared/Paginations";

const Products = () => {
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const { products, categories, pagination } = useSelector((state) => state.products);
  const dispatch = useDispatch();
  useProductFilter();

  useEffect(() => {
    dispatch(fetchCategories());
  }, [dispatch]);

  return (
    <div className="max-w-7xl mx-auto lg:px-8 sm:px-6 px-4 py-10">
      <div className="mb-6">
        <h1 className="text-3xl font-bold text-slate-900">Marketplace Listings</h1>
        <p className="text-sm text-slate-600 mt-1">
          Showing {pagination?.totalElements ?? products?.length ?? 0} verified C2C listings across Pakistan
        </p>
      </div>

      <Filter categories={categories || []} />

      {isLoading ? (
        <Loader />
      ) : errorMessage ? (
        <div className="flex justify-center items-center h-[200px] mt-8 bg-white rounded-xl border border-slate-200">
          <FaExclamationTriangle className="text-amber-600 text-2xl mr-2" />
          <span className="text-slate-800 font-medium">{errorMessage}</span>
        </div>
      ) : !products || products.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-20 mt-8 bg-white rounded-xl border border-slate-200 text-slate-600">
          <FaBoxOpen className="text-4xl mb-3 text-slate-400" />
          <h2 className="text-lg font-semibold text-slate-800">No matching listings found</h2>
          <p className="text-sm text-slate-500 mt-1">Try adjusting your keyword, category, condition, or PKR price range.</p>
        </div>
      ) : (
        <div className="min-h-[500px]">
          <div className="pb-6 pt-8 grid xl:grid-cols-4 lg:grid-cols-3 sm:grid-cols-2 gap-6">
            {products.map((item) => (
              <ProductCard key={item.productId} {...item} />
            ))}
          </div>
          <div className="flex justify-center pt-8">
            <Paginations
              numberOfPage={pagination?.totalPages}
              totalProducts={pagination?.totalElements}
            />
          </div>
        </div>
      )}
    </div>
  );
};

export default Products;
