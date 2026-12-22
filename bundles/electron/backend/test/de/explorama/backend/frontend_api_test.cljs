(ns de.explorama.backend.frontend-api-test
  (:require [cljs.test :refer-macros [deftest is use-fixtures]]
            [de.explorama.backend.frontend-api :as sut]
            [de.explorama.shared.common.transit :as transit]))

(def ^:private previous-window (atom nil))
(def ^:private sent (atom []))
(def ^:private ui-request-handler (atom nil))

(use-fixtures :each
  {:before (fn []
             (reset! previous-window (aget js/globalThis "window"))
             (reset! sent [])
             (aset js/globalThis "window"
                   #js{"sendToUi" #(swap! sent conj %)
                       "setUiRequestHandler" #(reset! ui-request-handler %)}))
   :after (fn []
            (aset js/globalThis "window" @previous-window))})

(deftest request-and-response-cross-the-port-as-strings
  (let [received (atom nil)]
    (sut/register-routes {::echo (fn [{:keys [client-callback user-info]} params]
                                   (reset! received {:user-info user-info :params params})
                                   (client-callback {:rows (map inc (range 3))}))})
    (sut/init)
    (@ui-request-handler
     (transit/write-str [::echo
                         {:client-callback [:ui/result "frame-1"]
                          :user-info {:username "test"}}
                         {"country" #{"A" "B"}}
                         [1 2.5 nil]]))
    (is (= {:user-info {:username "test"}
            :params [{"country" #{"A" "B"}} [1 2.5 nil]]}
           @received))
    (is (every? string? @sent))
    (is (= [[:ui/result "frame-1" {:rows [1 2 3]}]]
           (map transit/read-str @sent)))))
