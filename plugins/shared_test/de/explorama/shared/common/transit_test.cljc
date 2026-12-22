(ns de.explorama.shared.common.transit-test
  (:require [clojure.edn :as edn]
            [clojure.test :as t]
            [de.explorama.shared.common.transit :as sut]))

(defn- round-trip [value]
  (sut/read-str (sut/write-str value)))

(def ^:private values
  {:scalars [nil true false 0 -1 1.5 1e21 1e-7 9007199254740991 "" "text" "ümläut 漢字 😀" "\"quoted\"\n\\"]
   :escaped-strings ["~:not-a-keyword" "^ " "^0" "~" "^" "`" "~#set"]
   :keywords [:a :a/b :de.explorama.shared.data-format.filter/op 'sym 'ns/sym]
   :event {"id" "1" "date" "1990-05-01" "country" ["A" "B"] "fatalities" 3
           "location" [[1.5 2.5]] "notes" nil}
   :map-keys {["bucket" 1] {:a 1} {"year" "1990"} #{1 2} nil :nil-key 1 :one}
   :sets #{"a" :b 3 #{4}}
   :large-map (zipmap (map #(str "key-" %) (range 100)) (range 100))
   :sorted [(sorted-map 2 :b 1 :a) (sorted-set 3 1 2)]
   :seqs [(list 1 2) (map inc [1 2]) (range 3) (range 0 1 0.5) (rest [1 2 3]) (rseq [1 2])
          (keys {:a 1}) (vals {:a 1}) (seq {:a 1}) (first {:a 1}) (repeat 2 :x)
          (take 2 (iterate inc 1)) (take 3 (cycle [1 2])) (cons 1 [2]) ()]
   :uuid #uuid "f81d4fae-7dec-11d0-a765-00a0c91e6bf6"
   :inst #inst "2020-01-02T03:04:05.678-00:00"})

(t/deftest round-trip-equals-edn-round-trip
  (doseq [[label value] values]
    (t/testing label
      (t/is (= value (round-trip value)))
      (t/is (= (edn/read-string (pr-str value)) (round-trip value))))))

(t/deftest collection-types-survive
  (t/is (vector? (round-trip [1 2])))
  (t/is (seq? (round-trip (range 3))))
  (t/is (set? (round-trip #{1})))
  (t/is (map? (round-trip {"a" 1})))
  (t/is (uuid? (round-trip (:uuid values)))))

(t/deftest unsupported-values-are-rejected
  (t/is (thrown? #?(:clj Throwable :cljs :default)
                 (sut/write-str {:callback (fn [])}))))
