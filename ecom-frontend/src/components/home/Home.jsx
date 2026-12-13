import { useDispatch, useSelector } from "react-redux";
import HeroBanner from "./HeroBanner";
import { useEffect } from "react";
import { fetchCategories, fetchProducts } from "../../store/actions";
import ProductCard from "../shared/ProductCard";
import Loader from "../shared/Loader";
import { FaArrowRight, FaExclamationTriangle } from "react-icons/fa";
import { Link } from "react-router-dom";
import { PAKISTAN_CATEGORIES } from "../../utils";

const Home = () => {
  const dispatch = useDispatch();
  const { products, categories } = useSelector((state) => state.products);
  const { isLoading, errorMessage } = useSelector((state) => state.errors);

  useEffect(() => {
    dispatch(fetchProducts("pageNumber=0&pageSize=8&sortBy=createdAt&sortOrder=desc"));
    dispatch(fetchCategories());
  }, [dispatch]);

  const catList = categories?.length ? categories.map((c) => c.categoryName) : PAKISTAN_CATEGORIES;
  const featured = (products || []).filter((p) => p.featured).slice(0, 4);
  const recent = (products || []).slice(0, 8);

  return (
    <div className="max-w-7xl mx-auto lg:px-8 sm:px-6 px-4 pb-12">
      <div className="py-6">
        <HeroBanner />
      </div>

      {/* Categories Strip */}
      <section className="py-6">
        <div className="flex items-center justify-between mb-4">
          <h2 className="text-xl font-bold text-slate-900">Browse Categories</h2>
          <Link to="/products" className="text-sm font-semibold text-[#0F766E] hover:underline flex items-center gap-1">
            View All <FaArrowRight className="text-xs" />
          </Link>
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-5 gap-3">
          {catList.slice(0, 10).map((cat) => (
            <Link
              key={cat}
              to={`/products?category=${encodeURIComponent(cat)}`}
              className="bg-white border border-slate-200 hover:border-[#0F766E] hover:shadow-sm rounded-lg px-4 py-3 text-sm font-semibold text-slate-800 text-center transition"
            >
              {cat}
            </Link>
          ))}
        </div>
      </section>

      {/* Featured Products */}
      {featured.length > 0 && (
        <section className="py-6">
          <div className="flex items-center justify-between mb-5">
            <div>
              <h2 className="text-2xl font-bold text-slate-900">Featured C2C Listings</h2>
              <p className="text-sm text-slate-600">Handpicked verified deals from Pakistani individual sellers</p>
            </div>
            <Link to="/products" className="text-sm font-semibold text-[#0F766E] hover:underline">
              Explore Marketplace
            </Link>
          </div>
          <div className="grid xl:grid-cols-4 lg:grid-cols-3 sm:grid-cols-2 gap-6">
            {featured.map((item) => (
              <ProductCard key={`feat-${item.productId}`} {...item} />
            ))}
          </div>
        </section>
      )}

      {/* Recently Added */}
      <section className="py-6">
        <div className="flex items-center justify-between mb-5">
          <div>
            <h2 className="text-2xl font-bold text-slate-900">Recently Added</h2>
            <p className="text-sm text-slate-600">Latest items listed across all categories in PKR</p>
          </div>
          <Link to="/products" className="text-sm font-semibold text-[#0F766E] hover:underline flex items-center gap-1">
            See All Products <FaArrowRight className="text-xs" />
          </Link>
        </div>

        {isLoading ? (
          <Loader />
        ) : errorMessage ? (
          <div className="flex justify-center items-center h-[160px] bg-white rounded-lg border border-slate-200">
            <FaExclamationTriangle className="text-amber-600 text-2xl mr-2" />
            <span className="text-slate-700 font-medium">{errorMessage}</span>
          </div>
        ) : (
          <div className="grid xl:grid-cols-4 lg:grid-cols-3 sm:grid-cols-2 gap-6">
            {recent.map((item) => (
              <ProductCard key={item.productId} {...item} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
};

export default Home;
