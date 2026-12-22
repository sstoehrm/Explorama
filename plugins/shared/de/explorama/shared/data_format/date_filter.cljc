(ns de.explorama.shared.data-format.date-filter
  (:require
   [de.explorama.shared.data-format.filter :as filter]
   [de.explorama.shared.data-format.dates :as dates]
   [de.explorama.shared.data-format.filter-functions :as ff]))

(defn- transparent?
  "Returns true iff the filter-definition is empty, i.e. obviously not filtering anything"
  [filter-def]
  (or (nil? filter-def)
      (#{[:and] [:or]} filter-def)))

(def date-keys #{::dates/week ::dates/weekday ::dates/year ::dates/month ::dates/full-date})

(defn filter-contains-date? [f]
  (if (map? f)
    (date-keys (get f ::filter/prop))
    (some filter-contains-date?
          (rest f))))

(defn- date-check
  "Every date prop derives from the event's date string alone, so the result is computed once per distinct string."
  [instance date-filter]
  (let [check-parsed (filter/compile-filter ff/default-impl date-filter)
        check-undated (filter/compile-filter instance date-filter)
        results (volatile! {})]
    (fn [data]
      (if-let [date-str (ff/get instance data "date")]
        (let [known (get @results date-str)]
          (if (nil? known)
            (let [result (check-parsed (dates/parse date-str))]
              (vswap! results assoc date-str result)
              result)
            known))
        (check-undated data)))))

(defn- compile-dates [instance f]
  (cond
    (and (map? f) (filter-contains-date? f)) (date-check instance f)
    (sequential? f) (mapv (partial compile-dates instance) f)
    :else f))

(defn group-by-data [instance f ms]
  (filter/group-by-data instance (compile-dates instance f) ms))

(defn filter-data [instance f ms]
  (filter/filter-data instance (compile-dates instance f) ms))

(defn group-by-data-api
  ([filter-def coll instance]
   (if (transparent? filter-def)
     (as-> (ff/->ds instance {false []})
           $
       (ff/assoc instance $ true coll))
     (group-by-data instance filter-def coll)))
  ([f ms]
   (group-by-data f ms ff/default-impl)))

(defn filter-data-api [filter-def coll & [instance]]
  (if (transparent? filter-def)
    coll
    (filter-data (or instance ff/default-impl) filter-def coll)))

(defn check-datapoint
  "Test if one single datapoint conforms to the given filter-definition.
   Returns true/false."
  [filter-def datapoint & [instance]]
  (let [instance (or instance ff/default-impl)]
    (if (transparent? filter-def)
      true
      (filter/check-datapoint instance (compile-dates instance filter-def) datapoint))))
