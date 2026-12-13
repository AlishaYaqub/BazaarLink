import { Swiper, SwiperSlide } from "swiper/react";
import "swiper/css/navigation";
import "swiper/css/pagination";
import "swiper/css";
import { Autoplay, Pagination, Navigation } from "swiper/modules";
import { bannerLists } from "../../utils";
import { Link } from "react-router-dom";
import { FaArrowRight, FaCheckCircle } from "react-icons/fa";

const bgThemes = [
  "bg-[#0F2942]",
  "bg-[#134E4A]",
  "bg-[#1E293B]",
];

const HeroBanner = () => {
  return (
    <div className="rounded-xl overflow-hidden shadow-md border border-slate-200">
      <Swiper
        grabCursor={true}
        autoplay={{ delay: 5000, disableOnInteraction: false }}
        navigation
        modules={[Pagination, Navigation, Autoplay]}
        pagination={{ clickable: true }}
        slidesPerView={1}
      >
        {bannerLists.map((item, i) => (
          <SwiperSlide key={item.id}>
            <div className={`${bgThemes[i % bgThemes.length]} text-white px-8 sm:px-14 py-12 sm:py-16`}>
              <div className="max-w-3xl space-y-4">
                <span className="inline-block px-3 py-1 rounded-full bg-white/10 border border-white/20 text-xs font-semibold tracking-wider text-teal-200">
                  {item.tag}
                </span>
                <h1 className="text-3xl sm:text-5xl font-extrabold leading-tight">
                  {item.title}
                </h1>
                <p className="text-lg sm:text-xl font-medium text-teal-200">
                  {item.subtitle}
                </p>
                <p className="text-slate-200 text-sm sm:text-base max-w-2xl leading-relaxed">
                  {item.description}
                </p>
                <div className="pt-2 flex flex-wrap items-center gap-4">
                  <Link
                    to={item.link}
                    className="inline-flex items-center gap-2 bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold px-6 py-3 rounded-lg transition shadow-sm"
                  >
                    {item.cta}
                    <FaArrowRight className="text-xs" />
                  </Link>
                  <Link
                    to="/register"
                    className="inline-flex items-center gap-2 bg-white/10 hover:bg-white/20 text-white font-semibold px-5 py-3 rounded-lg transition border border-white/20"
                  >
                    Start Selling on BazaarLink
                  </Link>
                </div>
                <div className="pt-3 flex flex-wrap gap-5 text-xs text-slate-300">
                  <span className="flex items-center gap-1.5"><FaCheckCircle className="text-teal-400" /> Prices in PKR</span>
                  <span className="flex items-center gap-1.5"><FaCheckCircle className="text-teal-400" /> Cash on Delivery Nationwide</span>
                  <span className="flex items-center gap-1.5"><FaCheckCircle className="text-teal-400" /> Verified Individual Stores</span>
                </div>
              </div>
            </div>
          </SwiperSlide>
        ))}
      </Swiper>
    </div>
  );
};

export default HeroBanner;
