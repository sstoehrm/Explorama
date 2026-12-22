(ns de.explorama.backend.expdb.persistence.common-sqlite-test
  (:require [cljs.test :refer-macros [deftest is testing use-fixtures]]
            [de.explorama.backend.expdb.persistence.backend-simple :as backend-simple]
            [de.explorama.backend.expdb.persistence.common-sqlite :as sut]
            [de.explorama.backend.expdb.persistence.simple :as itf]))

(def ^:private node-fs (js/require "fs"))

(def ^:private db-key "de.explorama.backend.expdb.common-sqlite-test.sqlite3")

(defn- delete-db []
  (doseq [suffix ["" "-wal" "-shm"]]
    (.rmSync node-fs (str db-key suffix) #js{:force true})))

(use-fixtures :each {:before delete-db :after delete-db})

(def ^:private tile {:data {"id-1" {"date" "1990-05-01" "country" ["A" "B"] "location" [[1.5 2.5]]}}
                     :attributes #{"country" "date"}})

(defn- insert-edn-row [bucket k v]
  (let [db (sut/create-db db-key bucket)]
    (.run (.prepare db (str "INSERT INTO " (sut/table-name bucket) " (key,value) VALUES (?, ?)"))
          (pr-str k)
          (pr-str v))
    (sut/db-close db)))

(deftest reads-rows-written-as-edn
  (insert-edn-row "b" "old" tile)
  (insert-edn-row "b" {:map-key 1} [1 2])
  (sut/db-set+ db-key "b" {"new" tile})
  (testing "next to transit rows"
    (is (= {"old" tile "new" tile} (sut/db-get+ db-key "b" ["old" "new"])))
    (is (= {"old" tile "new" tile {:map-key 1} [1 2]} (sut/dump db-key "b"))))
  (testing "through the simple backend"
    (with-redefs [de.explorama.backend.expdb.persistence.backend-simple/db-key db-key]
      (is (= {"old" tile "new" tile {:map-key 1} [1 2]}
             (itf/get+ (backend-simple/->Backend "b" nil))))))
  (testing "until they are overwritten or deleted"
    (sut/db-set+ db-key "b" {"old" {:changed true}})
    (sut/db-del+ db-key "b" [{:map-key 1}])
    (is (= {"old" {:changed true} "new" tile} (sut/dump db-key "b")))))

(deftest set-dump-round-trips
  (sut/set-dump db-key "b" {"k" tile :other nil})
  (is (= {"k" tile :other nil} (sut/dump db-key "b"))))
