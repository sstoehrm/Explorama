(ns de.explorama.shared.common.transit
  "Transit JSON strings for values that would otherwise be printed and read as EDN."
  (:require [cognitect.transit :as transit])
  #?(:clj (:import [java.io ByteArrayInputStream ByteArrayOutputStream]
                   [java.nio.charset StandardCharsets])))

#?(:cljs
   (defn- fallback-tag [v]
     (cond
       (map? v) "map"
       (sequential? v) "list"
       :else (throw (ex-info "Value can not be written as transit" {:type (type v)})))))

#?(:cljs
   (defn- fallback-rep [v]
     (if (map? v)
       (into {} v)
       (transit/tagged-value "array" (into-array v)))))

#?(:cljs
   (def ^:private writer
     (transit/writer :json
                     {:handlers {:default (transit/write-handler fallback-tag fallback-rep)}})))

#?(:cljs
   (def ^:private reader
     (transit/reader :json {:handlers {"u" uuid}})))

(defn write-str [value]
  #?(:clj (let [out (ByteArrayOutputStream. 4096)]
            (transit/write (transit/writer out :json) value)
            (.toString out StandardCharsets/UTF_8))
     :cljs (transit/write writer value)))

(defn read-str [^String s]
  #?(:clj (-> (.getBytes s StandardCharsets/UTF_8)
              (ByteArrayInputStream.)
              (transit/reader :json)
              (transit/read))
     :cljs (transit/read reader s)))
