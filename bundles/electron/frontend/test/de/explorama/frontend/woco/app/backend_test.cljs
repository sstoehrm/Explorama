(ns de.explorama.frontend.woco.app.backend-test
  (:require [cljs.test :refer-macros [deftest is use-fixtures]]
            [de.explorama.frontend.common.frontend-interface :as fi]
            [de.explorama.frontend.woco.app.backend :as sut]
            [de.explorama.shared.common.transit :as transit]
            [re-frame.core :as re-frame]))

(def ^:private previous-api (atom nil))
(def ^:private sent (atom []))

(use-fixtures :each
  {:before (fn []
             (reset! previous-api (aget js/window "electronAPI"))
             (reset! sent [])
             (aset js/window "electronAPI" #js{"sendToWorker" #(swap! sent conj %)}))
   :after (fn []
            (aset js/window "electronAPI" @previous-api))})

(deftest sends-events-as-strings
  (with-redefs [fi/call-api (fn [endpoint & _]
                              (get {:user-info-sub {:username "test"} :client-id-sub "client-1"} endpoint))]
    (sut/send [:route {:client-callback [:done]} {"country" #{"A" "B"}} (range 3)]))
  (is (every? string? @sent))
  (is (= [[:route
           {:client-callback [:done] :user-info {:username "test"} :client-id "client-1"}
           {"country" #{"A" "B"}}
           [0 1 2]]]
         (map transit/read-str @sent))))

(deftest dispatches-received-events
  (let [dispatched (atom [])]
    (with-redefs [re-frame/dispatch #(swap! dispatched conj %)]
      (sut/listen (transit/write-str [:ui/result {:rows [1 2 3]}]))
      (sut/listen (transit/write-str nil)))
    (is (= [[:ui/result {:rows [1 2 3]}]] @dispatched))))
