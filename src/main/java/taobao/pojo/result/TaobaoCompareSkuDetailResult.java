package taobao.pojo.result;

import auxiliaryCommon.pojo.result.CommonResult;
import taobao.pojo.type.TaobaoSkuDetailCompareResultType;

public class TaobaoCompareSkuDetailResult extends CommonResult {

	private TaobaoSkuDetailCompareResultType type;

	public TaobaoSkuDetailCompareResultType getType() {
		return type;
	}

	public void setType(TaobaoSkuDetailCompareResultType type) {
		this.type = type;
	}

	@Override
	public String toString() {
		return "TaobaoCompareSkuDetailResult [type=" + type + "]";
	}

}
