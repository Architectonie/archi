package org.artec.websock;

import io.ipfs.api.IPFS;

public class IpfsTest {

	public static void main(String[] args) {
		IPFS ipfs = new IPFS("/ip4/127.0.0.1/tcp/5001");
	}
}
