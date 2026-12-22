(ns de.explorama.backend.expdb.persistence.common-sqlite-test
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [de.explorama.backend.expdb.persistence.common-sqlite :as sut])
  (:import [java.sql Connection PreparedStatement]))

(def ^:private db-key "de.explorama.backend.expdb.common-sqlite-test.sqlite3")

(use-fixtures :each (fn [test-fn]
                      (try
                        (test-fn)
                        (finally
                          (io/delete-file db-key true)))))

(def ^:private tile {:data {"id-1" {"date" "1990-05-01" "country" ["A" "B"] "location" [[1.5 2.5]]}}
                     :attributes #{"country" "date"}})

(defn- insert-edn-row [bucket k v]
  (with-open [^Connection db (sut/create-db db-key bucket)
              ^PreparedStatement stm (.prepareStatement db (str "INSERT INTO " (sut/table-name bucket) " (key,value) VALUES (?, ?)"))]
    (.setString stm 1 (pr-str k))
    (.setString stm 2 (pr-str v))
    (.executeUpdate stm)))

(deftest reads-rows-written-as-edn
  (insert-edn-row "b" "old" tile)
  (insert-edn-row "b" {:map-key 1} [1 2])
  (sut/db-set+ db-key "b" {"new" tile})
  (testing "next to transit rows"
    (is (= {"old" tile "new" tile} (sut/db-get+ db-key "b" ["old" "new"])))
    (is (= {"old" tile "new" tile {:map-key 1} [1 2]} (sut/dump db-key "b"))))
  (testing "until they are overwritten or deleted"
    (sut/db-set+ db-key "b" {"old" {:changed true}})
    (sut/db-del+ db-key "b" [{:map-key 1}])
    (is (= {"old" {:changed true} "new" tile} (sut/dump db-key "b")))))

(deftest set-dump-round-trips
  (sut/set-dump db-key "b" {"k" tile :other nil})
  (is (= {"k" tile :other nil} (sut/dump db-key "b"))))
