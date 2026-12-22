(ns de.explorama.backend.expdb.persistence.value-codec
  (:require [clojure.edn :as edn]
            [clojure.string :as str]
            [de.explorama.shared.common.transit :as transit]))

(def ^:private transit-marker
  "Never the start of printed EDN, so it separates transit rows from EDN rows in existing databases."
  "~transit:")

(defn encode [value]
  (str transit-marker (transit/write-str value)))

(defn decode [^String stored]
  (if (str/starts-with? stored transit-marker)
    (transit/read-str (subs stored (count transit-marker)))
    (edn/read-string stored)))
