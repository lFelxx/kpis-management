import React from "react";
import { Adviser } from "../../../../core/domain/Adviser/Adviser";
import { motion } from 'framer-motion';
import FeaturedAdviserCard from "../cards/FeaturedAdviserCard";

interface Props {
    bestAdviser: Adviser | null;
    worstAdviser: Adviser | null;
}

const FeaturedAdvisersSection: React.FC<Props> = ({ bestAdviser, worstAdviser }) =>{
    // Sin ventas en el mes no hay mejor ni peor: el "mejor" sería cualquiera con $0
    const hasSales = (bestAdviser?.currentMonthSales ?? 0) > 0;
    return (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
          className="mb-8 grid grid-cols-1 md:grid-cols-2 gap-6"
        >
          <FeaturedAdviserCard adviser={hasSales ? bestAdviser : null} type="best" />
          <FeaturedAdviserCard adviser={hasSales ? worstAdviser : null} type="worst" />
        </motion.div>
      );
};

export default FeaturedAdvisersSection;